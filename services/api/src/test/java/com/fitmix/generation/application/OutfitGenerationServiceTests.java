package com.fitmix.generation.application;

import com.fitmix.provider.application.ImageGenerationPort;
import com.fitmix.provider.application.ImageProviderTimeoutException;
import com.fitmix.provider.domain.GeneratedImage;
import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationResult;
import com.fitmix.provider.domain.ReferenceImageRole;
import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.application.StoredObject;
import com.fitmix.storage.config.StorageProperties;
import com.fitmix.generation.domain.OutfitWork;
import com.fitmix.generation.domain.OutfitGenerationRun;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutfitGenerationServiceTests {
    private static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");

    @Test
    void combinesSelectedReferencesAndPersistsGeneratedWork() {
        InMemoryStore store = new InMemoryStore();
        InMemoryStorage storage = new InMemoryStorage();
        FakeGeneration generation = new FakeGeneration();
        OutfitGenerationService service = new OutfitGenerationService(
                store, generation, storage,
                new StorageProperties("local", Path.of("uploads"), "fitmix", "us-east-1", "", "", "", true, 1024),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        OutfitWork work = service.generate(
                UUID.randomUUID(), "make it editorial", List.of(new GenerationImage(
                        ReferenceImageRole.GARMENT, "shirt.png", "image/png", 3,
                        new ByteArrayInputStream(new byte[]{1, 2, 3})
                ))
        );

        assertEquals("make it editorial", work.prompt());
        assertTrue(work.objectKey().contains("/works/"));
        assertEquals(1, generation.commands.size());
        assertEquals(1, generation.commands.getFirst().referenceImages().size());
        assertEquals(1, store.items.size());
        assertEquals(OutfitGenerationRun.Status.COMPLETED, store.runs.get(work.id()).status());
        assertTrue(storage.keys.stream().anyMatch(key -> key.contains("/works/")));
    }

    @Test
    void recordsTimeoutWithoutSavingAWorkAndCleansUpTheUploadedReference() {
        UUID userId = UUID.randomUUID();
        InMemoryStore store = new InMemoryStore();
        InMemoryStorage storage = new InMemoryStorage();
        OutfitGenerationService service = new OutfitGenerationService(
                store, command -> {
                    assertEquals(OutfitGenerationRun.Status.PROCESSING, store.findRuns(userId, 1, 0).getFirst().status());
                    throw new ImageProviderTimeoutException(null);
                }, storage,
                new StorageProperties("local", Path.of("uploads"), "fitmix", "us-east-1", "", "", "", true, 1024),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        assertThrows(ImageProviderTimeoutException.class, () -> service.generate(userId, "test prompt",
                List.of(new GenerationImage(ReferenceImageRole.GARMENT, "shirt.png", "image/png", 1,
                        new ByteArrayInputStream(new byte[]{1})))));
        OutfitGenerationRun run = service.history(userId, 12, 0).getFirst();
        assertEquals(OutfitGenerationRun.Status.FAILED, run.status());
        assertEquals("PROVIDER_TIMEOUT", run.errorCode());
        assertTrue(store.items.isEmpty());
        assertTrue(storage.keys.isEmpty());
    }

    @Test
    void rejectsGenerationWithoutAnyReference() {
        OutfitGenerationService service = new OutfitGenerationService(
                new InMemoryStore(), new FakeGeneration(), new InMemoryStorage(),
                new StorageProperties("local", Path.of("uploads"), "fitmix", "us-east-1", "", "", "", true, 1024),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        assertThrows(InvalidOutfitGenerationException.class,
                () -> service.generate(UUID.randomUUID(), "", List.of()));
    }

    private static final class FakeGeneration implements ImageGenerationPort {
        private final List<GenerationCommand> commands = new ArrayList<>();

        @Override
        public GenerationResult generate(GenerationCommand command) {
            commands.add(command);
            return new GenerationResult("fake", "fake-model", List.of(new GeneratedImage(new byte[]{9, 8}, "image/png")), "request-1");
        }
    }

    private static final class InMemoryStorage implements ObjectStoragePort {
        private final List<String> keys = new ArrayList<>();

        @Override
        public StoredObject put(String key, InputStream content, long contentLength, String mediaType) {
            try { content.readAllBytes(); } catch (java.io.IOException exception) { throw new IllegalStateException(exception); }
            keys.add(key);
            return new StoredObject(key, mediaType, contentLength);
        }

        @Override public byte[] get(String key) { return new byte[]{9, 8}; }
        @Override public void delete(String key) { keys.remove(key); }
    }

    private static final class InMemoryStore implements OutfitWorkStore {
        private final List<OutfitWork> items = new ArrayList<>();
        private final Map<UUID, OutfitGenerationRun> runs = new LinkedHashMap<>();
        private final Map<UUID, UUID> owners = new LinkedHashMap<>();

        @Override
        public void startRun(UUID id, UUID userId, String prompt, Instant now) {
            owners.put(id, userId);
            runs.put(id, new OutfitGenerationRun(id, prompt, OutfitGenerationRun.Status.PROCESSING, null, now, null));
        }

        @Override
        public void failRun(UUID id, String errorCode, Instant now) {
            finish(id, OutfitGenerationRun.Status.FAILED, errorCode, now);
        }

        @Override
        public List<OutfitGenerationRun> findRuns(UUID userId, int limit, long offset) {
            return runs.values().stream().filter(run -> userId.equals(owners.get(run.id()))).skip(offset).limit(limit).toList();
        }

        @Override
        public void save(OutfitWork work) {
            items.add(work);
            finish(work.id(), OutfitGenerationRun.Status.COMPLETED, null, work.createdAt());
        }

        private void finish(UUID id, OutfitGenerationRun.Status status, String errorCode, Instant endedAt) {
            OutfitGenerationRun started = runs.get(id);
            runs.put(id, new OutfitGenerationRun(id, started.prompt(), status, errorCode, started.createdAt(), endedAt));
        }

        @Override public List<OutfitWork> findByUserId(UUID userId) { return items.stream().filter(item -> item.userId().equals(userId)).toList(); }
        @Override public Optional<OutfitWork> findByIdAndUserId(UUID id, UUID userId) { return items.stream().filter(item -> item.id().equals(id) && item.userId().equals(userId)).findFirst(); }
    }
}
