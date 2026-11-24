package com.fitmix.wardrobe.application;

import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.application.StoredObject;
import com.fitmix.storage.config.StorageProperties;
import com.fitmix.wardrobe.domain.WardrobeItem;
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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WardrobeServiceTests {
    private static final Instant NOW = Instant.parse("2026-11-24T10:00:00Z");

    private final InMemoryWardrobeStore store = new InMemoryWardrobeStore();
    private final InMemoryObjectStorage storage = new InMemoryObjectStorage();
    private final WardrobeService service = new WardrobeService(
            store,
            storage,
            new StorageProperties("local", Path.of("uploads"), "fitmix", "us-east-1", "", "", "", true, 10),
            Clock.fixed(NOW, ZoneOffset.UTC)
    );

    @Test
    void storesImageAndMetadataUnderUserScopedKey() {
        UUID userId = UUID.randomUUID();
        byte[] image = new byte[]{1, 2, 3};

        WardrobeItem item = service.upload(
                userId, "camera/photo.png", "image/png", image.length, new ByteArrayInputStream(image)
        );

        assertEquals("photo.png", item.originalFilename());
        assertTrue(item.originalObjectKey().startsWith("users/%s/wardrobe/".formatted(userId)));
        assertArrayEquals(image, storage.content);
        assertEquals(item, store.items.getFirst());
    }

    @Test
    void rejectsUnsupportedOrOversizedImageBeforeStorage() {
        assertThrows(InvalidWardrobeImageException.class, () -> service.upload(
                UUID.randomUUID(), "image.gif", "image/gif", 1, new ByteArrayInputStream(new byte[]{1})
        ));
        assertThrows(InvalidWardrobeImageException.class, () -> service.upload(
                UUID.randomUUID(), "large.png", "image/png", 11, new ByteArrayInputStream(new byte[11])
        ));
        assertEquals(0, storage.putCalls);
    }

    @Test
    void deletesStoredObjectWhenMetadataInsertFails() {
        store.failOnSave = true;

        assertThrows(IllegalStateException.class, () -> service.upload(
                UUID.randomUUID(), "image.png", "image/png", 1, new ByteArrayInputStream(new byte[]{1})
        ));

        assertEquals(1, storage.deleteCalls);
    }

    private static final class InMemoryObjectStorage implements ObjectStoragePort {
        private byte[] content;
        private String key;
        private int putCalls;
        private int deleteCalls;

        @Override
        public StoredObject put(String key, InputStream content, long contentLength, String mediaType) {
            try {
                this.key = key;
                this.content = content.readAllBytes();
                putCalls++;
                return new StoredObject(key, mediaType, contentLength);
            } catch (java.io.IOException exception) {
                throw new IllegalStateException(exception);
            }
        }

        @Override
        public byte[] get(String key) {
            return content.clone();
        }

        @Override
        public void delete(String key) {
            if (key.equals(this.key)) {
                deleteCalls++;
                content = null;
            }
        }
    }

    private static final class InMemoryWardrobeStore implements WardrobeItemStore {
        private final List<WardrobeItem> items = new ArrayList<>();
        private boolean failOnSave;

        @Override
        public void save(WardrobeItem item) {
            if (failOnSave) {
                throw new IllegalStateException("database unavailable");
            }
            items.add(item);
        }

        @Override
        public List<WardrobeItem> findByUserId(UUID userId) {
            return items.stream().filter(item -> item.userId().equals(userId)).toList();
        }

        @Override
        public Optional<WardrobeItem> findByIdAndUserId(UUID id, UUID userId) {
            return items.stream()
                    .filter(item -> item.id().equals(id) && item.userId().equals(userId))
                    .findFirst();
        }
    }
}
