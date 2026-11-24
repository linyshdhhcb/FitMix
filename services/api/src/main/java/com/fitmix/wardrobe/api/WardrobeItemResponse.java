package com.fitmix.wardrobe.api;

import com.fitmix.wardrobe.domain.WardrobeItemStatus;

import java.time.Instant;
import java.util.UUID;

public record WardrobeItemResponse(
        UUID id,
        String originalFilename,
        String mediaType,
        long sizeBytes,
        WardrobeItemStatus status,
        String originalUrl,
        Instant createdAt
) {
}
