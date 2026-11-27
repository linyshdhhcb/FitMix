package com.fitmix.analysis.application;

import com.fitmix.analysis.domain.AnalysisLibraryItem;
import com.fitmix.analysis.domain.AnalysisResult;
import com.fitmix.analysis.domain.AnalysisResultStatus;
import com.fitmix.analysis.domain.AnalysisResultType;
import com.fitmix.analysis.domain.AnalysisTask;
import com.fitmix.analysis.domain.AnalysisTaskStatus;
import com.fitmix.provider.application.ImageGenerationPort;
import com.fitmix.provider.domain.GeneratedImage;
import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationPurpose;
import com.fitmix.provider.domain.GenerationResult;
import com.fitmix.provider.domain.ReferenceImageRole;
import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.application.StoredObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalysisTaskWorkerTests {
    private static final Instant NOW = Instant.parse("2026-11-24T10:00:00Z");
    private static final byte[] CATALOG_POSE = catalogPose();

    private final InMemoryAnalysisTaskStore store = new InMemoryAnalysisTaskStore();
    private final FakeImageGenerationPort imageGeneration = new FakeImageGenerationPort();
    private final InMemoryObjectStorage objectStorage = new InMemoryObjectStorage();
    private final AnalysisTaskWorker worker = new AnalysisTaskWorker(
            store, imageGeneration, objectStorage, Clock.fixed(NOW, ZoneOffset.UTC), Runnable::run
    );

    @BeforeEach
    void createTask() {
        UUID taskId = UUID.randomUUID();
        AnalysisTask task = new AnalysisTask(
                taskId, UUID.randomUUID(), "users/source.png", "source.png", "image/png", 3,
                AnalysisTaskStatus.PENDING, NOW, NOW
        );
        List<AnalysisResult> results = new ArrayList<>();
        for (AnalysisResultType type : AnalysisResultType.values()) {
            results.add(new AnalysisResult(
                    UUID.randomUUID(), taskId, type, AnalysisResultStatus.PENDING,
                    null, null, 0, NOW, NOW
            ));
        }
        store.create(task, results);
    }

    @Test
    void startsAllThreeProviderRequestsBeforeAnyCanFinish() {
        imageGeneration.started = new CountDownLatch(3);
        try (var executor = Executors.newFixedThreadPool(3)) {
            var parallelWorker = new AnalysisTaskWorker(
                    store, imageGeneration, objectStorage, Clock.fixed(NOW, ZoneOffset.UTC), executor);
            parallelWorker.process(store.task.id());
        }

        assertEquals(AnalysisTaskStatus.COMPLETED, store.task.status());
        assertEquals(3, objectStorage.objects.size());
        assertTrue(imageGeneration.commands.stream()
                .filter(command -> command.purpose() != GenerationPurpose.ANALYSIS_BACKGROUND)
                .allMatch(command -> command.size().equals("1024x1536")));
        for (GenerationCommand command : imageGeneration.commands) {
            assertEquals(ReferenceImageRole.SOURCE, command.referenceImages().getFirst().role());
            if (command.purpose() == GenerationPurpose.ANALYSIS_BACKGROUND) {
                assertEquals(1, command.referenceImages().size());
            } else {
                assertEquals(2, command.referenceImages().size());
                assertEquals(ReferenceImageRole.STYLE, command.referenceImages().get(1).role());
                assertTrue(command.referenceImages().get(1).inlineContent().length > 0);
            }
        }
    }

    @Test
    void createsAllThreeOutputsAndCompletesTask() {
        worker.process(store.task.id());

        assertEquals(AnalysisTaskStatus.COMPLETED, store.task.status());
        assertEquals(3, imageGeneration.commands.size());
        assertEquals(3, objectStorage.objects.size());
        assertTrue(store.results.stream().allMatch(result ->
                result.status() == AnalysisResultStatus.COMPLETED && result.attemptCount() == 1
        ));
    }

    @Test
    void rejectsColoredPoseWithoutStoringItAsACompletedResult() throws IOException {
        var photo = new BufferedImage(60, 90, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < photo.getHeight(); y++) {
            for (int x = 0; x < photo.getWidth(); x++) photo.setRGB(x, y, 0x6faac4);
        }
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(photo, "png", bytes);
        imageGeneration.pose = new GeneratedImage(bytes.toByteArray(), "image/png");

        worker.process(store.task.id());

        assertEquals(AnalysisTaskStatus.PARTIAL_SUCCESS, store.task.status());
        assertEquals(2, objectStorage.objects.size());
        AnalysisResult pose = store.results.stream().filter(result -> result.type() == AnalysisResultType.POSE)
                .findFirst().orElseThrow();
        assertEquals(AnalysisResultStatus.FAILED, pose.status());
        assertEquals("STYLE_MISMATCH", pose.errorCode());
    }

    private static byte[] catalogPose() {
        try (var stream = new ClassPathResource("analysis-style/pose/covers/full_sexy_P001_front.jpg").getInputStream()) {
            return stream.readAllBytes();
        } catch (IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    @Test
    void keepsSuccessfulOutputsWhenOneProviderCallFails() {
        imageGeneration.failedPurpose = GenerationPurpose.ANALYSIS_BACKGROUND;

        worker.process(store.task.id());

        assertEquals(AnalysisTaskStatus.PARTIAL_SUCCESS, store.task.status());
        assertEquals(2, objectStorage.objects.size());
        AnalysisResult failed = store.results.stream()
                .filter(result -> result.type() == AnalysisResultType.BACKGROUND)
                .findFirst()
                .orElseThrow();
        assertEquals(AnalysisResultStatus.FAILED, failed.status());
        assertEquals("ILLEGAL_STATE_EXCEPTION", failed.errorCode());
    }

    private static final class FakeImageGenerationPort implements ImageGenerationPort {
        private final List<GenerationCommand> commands = new CopyOnWriteArrayList<>();
        private GenerationPurpose failedPurpose;
        private CountDownLatch started;
        private GeneratedImage pose = new GeneratedImage(CATALOG_POSE, "image/jpeg");

        @Override
        public GenerationResult generate(GenerationCommand command) {
            commands.add(command);
            if (started != null) {
                started.countDown();
                try {
                    if (!started.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Provider requests did not overlap");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(exception);
                }
            }
            if (command.purpose() == failedPurpose) {
                throw new IllegalStateException("provider unavailable");
            }
            GeneratedImage result = command.purpose() == GenerationPurpose.ANALYSIS_POSE
                    ? pose : new GeneratedImage(CATALOG_POSE, "image/jpeg");
            return new GenerationResult("fake", "fake-image", List.of(result), "request");
        }
    }

    private static final class InMemoryObjectStorage implements ObjectStoragePort {
        private final Map<String, byte[]> objects = new ConcurrentHashMap<>();

        @Override
        public StoredObject put(String key, InputStream content, long contentLength, String mediaType) {
            try {
                objects.put(key, content.readAllBytes());
                return new StoredObject(key, mediaType, contentLength);
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
        }

        @Override
        public byte[] get(String key) {
            return objects.get(key).clone();
        }

        @Override
        public void delete(String key) {
            objects.remove(key);
        }
    }

    private static final class InMemoryAnalysisTaskStore implements AnalysisTaskStore {
        private AnalysisTask task;
        private final List<AnalysisResult> results = new ArrayList<>();

        @Override
        public void create(AnalysisTask task, List<AnalysisResult> results) {
            this.task = task;
            this.results.addAll(results);
        }

        @Override
        public Optional<AnalysisTask> findById(UUID taskId) {
            return task != null && task.id().equals(taskId) ? Optional.of(task) : Optional.empty();
        }

        @Override
        public Optional<AnalysisTask> findByIdAndUserId(UUID taskId, UUID userId) {
            return findById(taskId).filter(candidate -> candidate.userId().equals(userId));
        }

        @Override
        public List<AnalysisTask> findByUserId(UUID userId, int limit, long offset) {
            return Optional.ofNullable(task).filter(candidate -> candidate.userId().equals(userId))
                    .stream().skip(offset).limit(limit).toList();
        }

        @Override
        public List<AnalysisResult> findResults(UUID taskId) {
            return List.copyOf(results);
        }

        @Override
        public void saveToLibrary(UUID resultId, Instant now) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<AnalysisLibraryItem> findLibrary(UUID userId, AnalysisResultType type) {
            return List.of();
        }

        @Override
        public boolean markProcessing(UUID taskId, Instant now) {
            if (task.status() != AnalysisTaskStatus.PENDING) {
                return false;
            }
            task = withTaskStatus(AnalysisTaskStatus.PROCESSING, now);
            return true;
        }

        @Override
        public void markResultProcessing(UUID taskId, AnalysisResultType type, Instant now) {
            update(type, result -> new AnalysisResult(
                    result.id(), result.taskId(), result.type(), AnalysisResultStatus.PROCESSING,
                    result.objectKey(), result.errorCode(), result.attemptCount() + 1,
                    result.createdAt(), now
            ));
        }

        @Override
        public void markResultCompleted(UUID taskId, AnalysisResultType type, String objectKey, Instant now) {
            update(type, result -> new AnalysisResult(
                    result.id(), result.taskId(), result.type(), AnalysisResultStatus.COMPLETED,
                    objectKey, null, result.attemptCount(), result.createdAt(), now
            ));
        }

        @Override
        public void markResultFailed(UUID taskId, AnalysisResultType type, String errorCode, Instant now) {
            update(type, result -> new AnalysisResult(
                    result.id(), result.taskId(), result.type(), AnalysisResultStatus.FAILED,
                    null, errorCode, result.attemptCount(), result.createdAt(), now
            ));
        }

        @Override
        public void updateTaskStatus(UUID taskId, AnalysisTaskStatus status, Instant now) {
            task = withTaskStatus(status, now);
        }

        private AnalysisTask withTaskStatus(AnalysisTaskStatus status, Instant now) {
            return new AnalysisTask(
                    task.id(), task.userId(), task.sourceObjectKey(), task.sourceFilename(), task.mediaType(),
                    task.sizeBytes(), status, task.createdAt(), now
            );
        }

        private synchronized void update(
                AnalysisResultType type,
                java.util.function.UnaryOperator<AnalysisResult> operation
        ) {
            for (int index = 0; index < results.size(); index++) {
                if (results.get(index).type() == type) {
                    results.set(index, operation.apply(results.get(index)));
                    return;
                }
            }
        }
    }
}
