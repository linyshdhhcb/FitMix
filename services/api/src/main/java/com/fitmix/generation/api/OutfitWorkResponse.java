package com.fitmix.generation.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OutfitWorkResponse(
        UUID id,
        String mediaType,
        String prompt,
        String imageUrl,
        Instant createdAt,
        String provider,
        String model,
        long outputSizeBytes,
        String outputFilename,
        int generatedImageCount,
        List<OutfitWorkReferenceResponse> references
) {
    public OutfitWorkResponse {
        references = references == null ? List.of() : List.copyOf(references);
    }
}
