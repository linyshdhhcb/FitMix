package com.fitmix.analysis.application;

import com.fitmix.analysis.domain.AnalysisResult;
import com.fitmix.analysis.domain.AnalysisResultStatus;
import com.fitmix.analysis.domain.AnalysisResultType;
import com.fitmix.analysis.domain.AnalysisTask;
import com.fitmix.analysis.domain.AnalysisTaskStatus;
import com.fitmix.provider.application.ImageGenerationPort;
import com.fitmix.provider.application.ImageProviderTimeoutException;
import com.fitmix.provider.domain.GeneratedImage;
import com.fitmix.provider.domain.GenerationBackground;
import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationOperation;
import com.fitmix.provider.domain.GenerationPurpose;
import com.fitmix.provider.domain.ReferenceImage;
import com.fitmix.provider.domain.ReferenceImageRole;
import com.fitmix.storage.application.ObjectStoragePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
public class AnalysisTaskWorker {
    private static final Logger log = LoggerFactory.getLogger(AnalysisTaskWorker.class);

    private static final Map<AnalysisResultType, String> PROMPTS = Map.of(
            AnalysisResultType.GARMENT,
            """
            Produce one vertical studio product photo in the style of a ghost-mannequin outfit catalog.
            Arrange the visible garments, shoes and worn accessories together as one centered outfit,
            front-facing, with clear margins. Preserve colors, fabric, silhouette, pattern and layering.
            Replace the original scene with a smooth light gray studio background and a subtle grounding
            shadow. No visible person, skin, hair, face, mannequin, stand, hanger, flat lay, labels or
            collage. Do not invent shoes or clothing that is not visible in the reference.
            Image 1 (source) is the only source of garments. Image 2 (style) defines just the
            catalog presentation, neutral background and lighting. Never copy its garments or accessories.
            """,
            AnalysisResultType.BACKGROUND,
            "Reconstruct only the background behind the person. Remove the person and clothing, filling occluded regions naturally. Do not add text.",
            AnalysisResultType.POSE,
            """
            Produce one vertical artist's pose sheet. Trace the subject's action, camera angle, perspective,
            foreshortening, crop, head direction, hand gestures and visible joints. Draw a single anonymous
            articulated artist's mannequin in thin black construction lines on pure white: blank oval head
            with simple guide lines, simplified torso and limbs, and clearly defined joint circles. Keep the
            original pose even if limbs are outside the frame. No photographs, identifiable face, hair,
            clothing details, colors, shading, scenery, props, text or skeleton keypoint overlays.
            Image 1 (source) supplies only the pose, composition and camera. Image 2 (style) supplies
            only the white background, monochrome stroke and articulated mannequin construction.
            Redraw the first pose in that style. Do not adopt the pose in the second image.
            """
    );

    private final AnalysisTaskStore store;
    private final ImageGenerationPort imageGeneration;
    private final ObjectStoragePort objectStorage;
    private final Clock clock;
    private final Executor resultExecutor;

    public AnalysisTaskWorker(
            AnalysisTaskStore store,
            ImageGenerationPort imageGeneration,
            ObjectStoragePort objectStorage,
            Clock clock,
            @Qualifier("analysisResultExecutor") Executor resultExecutor
    ) {
        this.store = store;
        this.imageGeneration = imageGeneration;
        this.objectStorage = objectStorage;
        this.clock = clock;
        this.resultExecutor = resultExecutor;
    }

    public void process(UUID taskId) {
        AnalysisTask task = store.findById(taskId).orElse(null);
        if (task == null || !store.markProcessing(taskId, clock.instant())) {
            log.debug("Analysis task {} skipped: missing or already processing", taskId);
            return;
        }
        log.info("Analysis task {} started for user {}", taskId, task.userId());

        CompletableFuture<?>[] jobs = Arrays.stream(AnalysisResultType.values())
                .map(type -> CompletableFuture.runAsync(() -> processResult(task, type), resultExecutor))
                .toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(jobs).join();

        List<AnalysisResult> results = store.findResults(taskId);
        long completed = results.stream()
                .filter(result -> result.status() == AnalysisResultStatus.COMPLETED)
                .count();
        AnalysisTaskStatus status = completed == AnalysisResultType.values().length
                ? AnalysisTaskStatus.COMPLETED
                : completed > 0 ? AnalysisTaskStatus.PARTIAL_SUCCESS : AnalysisTaskStatus.FAILED;
        store.updateTaskStatus(taskId, status, clock.instant());
        log.info("Analysis task {} finished as {} ({}/{} results)", taskId, status, completed, results.size());
    }

    private void processResult(AnalysisTask task, AnalysisResultType type) {
        store.markResultProcessing(task.id(), type, clock.instant());
        long startedAt = System.nanoTime();
        try {
            GeneratedImage image = imageGeneration.generate(command(task, type)).images().getFirst();
            AnalysisOutputStyle.verify(type, image);
            String extension = extensionFor(image.mediaType());
            String key = "users/%s/analysis/%s/%s/%s.%s".formatted(
                    task.userId(), task.id(), type.name().toLowerCase(Locale.ROOT),
                    UUID.randomUUID(), extension
            );
            byte[] content = image.content();
            objectStorage.put(key, new ByteArrayInputStream(content), content.length, image.mediaType());
            store.markResultCompleted(task.id(), type, key, clock.instant());
            log.info("Analysis task {} result {} completed in {} ms", task.id(), type, elapsedMillis(startedAt));
        } catch (RuntimeException exception) {
            String errorCode = errorCode(exception);
            store.markResultFailed(task.id(), type, errorCode, clock.instant());
            log.error("Analysis task {} result {} failed with {} after {} ms",
                    task.id(), type, errorCode, elapsedMillis(startedAt), exception);
        }
    }

    private GenerationCommand command(AnalysisTask task, AnalysisResultType type) {
        return new GenerationCommand(
                purpose(type),
                GenerationOperation.EDIT,
                PROMPTS.get(type),
                AnalysisOutputStyle.references(type, new ReferenceImage(
                        task.sourceObjectKey(), task.mediaType(), ReferenceImageRole.SOURCE
                )),
                1,
                type == AnalysisResultType.BACKGROUND ? "1024x1024" : "1024x1536",
                type == AnalysisResultType.BACKGROUND ? "high" : "medium",
                GenerationBackground.OPAQUE,
                null,
                null,
                task.id() + ":" + type.name().toLowerCase(Locale.ROOT)
        );
    }

    private GenerationPurpose purpose(AnalysisResultType type) {
        return switch (type) {
            case GARMENT -> GenerationPurpose.ANALYSIS_GARMENT;
            case BACKGROUND -> GenerationPurpose.ANALYSIS_BACKGROUND;
            case POSE -> GenerationPurpose.ANALYSIS_POSE;
        };
    }

    private String extensionFor(String mediaType) {
        return switch (mediaType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> "jpg";
            case "image/webp" -> "webp";
            default -> "png";
        };
    }

    private long elapsedMillis(long startedAtNanos) {
        return Duration.ofNanos(System.nanoTime() - startedAtNanos).toMillis();
    }

    private String errorCode(RuntimeException exception) {
        if (exception instanceof ImageProviderTimeoutException) return "PROVIDER_TIMEOUT";
        if (exception instanceof AnalysisStyleMismatchException) return "STYLE_MISMATCH";
        String simpleName = exception.getClass().getSimpleName();
        if (simpleName == null || simpleName.isBlank()) {
            return "PROVIDER_ERROR";
        }
        String code = simpleName.replaceAll("([a-z])([A-Z])", "$1_$2").toUpperCase(Locale.ROOT);
        return code.length() <= 64 ? code : "PROVIDER_ERROR";
    }
}
