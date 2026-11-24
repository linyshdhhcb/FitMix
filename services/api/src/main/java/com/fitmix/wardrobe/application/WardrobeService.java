package com.fitmix.wardrobe.application;

import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.config.StorageProperties;
import com.fitmix.wardrobe.domain.WardrobeItem;
import com.fitmix.wardrobe.domain.WardrobeItemStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class WardrobeService {
    private static final Logger log = LoggerFactory.getLogger(WardrobeService.class);

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final WardrobeItemStore store;
    private final ObjectStoragePort objectStorage;
    private final StorageProperties storageProperties;
    private final Clock clock;

    public WardrobeService(
            WardrobeItemStore store,
            ObjectStoragePort objectStorage,
            StorageProperties storageProperties,
            Clock clock
    ) {
        this.store = store;
        this.objectStorage = objectStorage;
        this.storageProperties = storageProperties;
        this.clock = clock;
    }

    public WardrobeItem upload(
            UUID userId,
            String originalFilename,
            String mediaType,
            long size,
            InputStream content
    ) {
        validate(mediaType, size);
        UUID id = UUID.randomUUID();
        String key = "users/%s/wardrobe/%s/original.%s".formatted(userId, id, EXTENSIONS.get(mediaType));
        objectStorage.put(key, content, size, mediaType);
        Instant now = clock.instant();
        WardrobeItem item = new WardrobeItem(
                id, userId, normalizeFilename(originalFilename), key, mediaType, size,
                WardrobeItemStatus.UPLOADED, now, now
        );
        try {
            store.save(item);
            log.info("Wardrobe item {} uploaded for user {} ({} bytes, {})", id, userId, size, mediaType);
            return item;
        } catch (RuntimeException exception) {
            try {
                objectStorage.delete(key);
            } catch (RuntimeException ignored) {
                exception.addSuppressed(ignored);
            }
            log.error("Failed to persist wardrobe item {} for user {}; stored object removed", id, userId, exception);
            throw exception;
        }
    }

    public List<WardrobeItem> list(UUID userId) {
        return store.findByUserId(userId);
    }

    public WardrobeImage originalImage(UUID userId, UUID itemId) {
        WardrobeItem item = store.findByIdAndUserId(itemId, userId)
                .orElseThrow(WardrobeItemNotFoundException::new);
        return new WardrobeImage(
                objectStorage.get(item.originalObjectKey()),
                item.mediaType(),
                item.originalFilename()
        );
    }

    private void validate(String mediaType, long size) {
        if (!EXTENSIONS.containsKey(mediaType)) {
            throw new InvalidWardrobeImageException("只支持 JPEG、PNG 或 WebP 图片");
        }
        if (size <= 0 || size > storageProperties.maxUploadBytes()) {
            throw new InvalidWardrobeImageException("图片为空或超过上传大小限制");
        }
    }

    private String normalizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "wardrobe-image";
        }
        String normalized = filename.replace('\\', '/');
        normalized = normalized.substring(normalized.lastIndexOf('/') + 1).trim();
        if (normalized.isBlank()) {
            return "wardrobe-image";
        }
        return normalized.length() <= 255 ? normalized : normalized.substring(normalized.length() - 255);
    }
}
