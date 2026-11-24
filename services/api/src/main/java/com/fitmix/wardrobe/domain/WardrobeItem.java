package com.fitmix.wardrobe.domain;

import java.time.Instant;
import java.util.UUID;

public record WardrobeItem(
        UUID id,
        UUID userId,
        String originalFilename,
        String originalObjectKey,
        String mediaType,
        long sizeBytes,
        WardrobeItemStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
