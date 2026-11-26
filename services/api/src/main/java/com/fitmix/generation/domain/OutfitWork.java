package com.fitmix.generation.domain;

import com.fitmix.provider.domain.ReferenceImageRole;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OutfitWork(
        UUID id,
        UUID userId,
        String objectKey,
        String mediaType,
        long outputSizeBytes,
        String provider,
        String model,
        String prompt,
        Instant createdAt,
        List<OutfitWorkReference> references
) {
    public OutfitWork {
        references = references == null ? List.of() : List.copyOf(references);
    }

    public record OutfitWorkReference(
            ReferenceImageRole role,
            String objectKey,
            String filename,
            String mediaType,
            long sizeBytes
    ) { }
}
