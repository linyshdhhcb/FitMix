package com.fitmix.generation.api;

import java.time.Instant;
import java.util.UUID;

public record OutfitWorkResponse(
        UUID id,
        String mediaType,
        String prompt,
        String imageUrl,
        Instant createdAt
) {
}
