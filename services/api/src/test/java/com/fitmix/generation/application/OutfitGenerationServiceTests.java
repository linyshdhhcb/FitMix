package com.fitmix.generation.application;

import com.fitmix.provider.application.ImageGenerationPort;
import com.fitmix.provider.domain.GeneratedImage;
import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationResult;
import com.fitmix.provider.domain.ReferenceImageRole;
import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.application.StoredObject;
import com.fitmix.storage.config.StorageProperties;
import com.fitmix.generation.domain.OutfitWork;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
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
        assertTrue(storage.keys.stream().anyMatch(key -> key.contains("/works/")));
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

        @Override public void save(OutfitWork work) { items.add(work); }
        @Override public List<OutfitWork> findByUserId(UUID userId) { return items.stream().filter(item -> item.userId().equals(userId)).toList(); }
        @Override public Optional<OutfitWork> findByIdAndUserId(UUID id, UUID userId) { return items.stream().filter(item -> item.id().equals(id) && item.userId().equals(userId)).findFirst(); }
    }
}
