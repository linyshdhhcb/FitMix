package com.fitmix.generation.domain;

import java.time.Instant;
import java.util.UUID;

public record OutfitWork(
        UUID id,
        UUID userId,
        String objectKey,
        String mediaType,
        String prompt,
        Instant createdAt
) {
}
