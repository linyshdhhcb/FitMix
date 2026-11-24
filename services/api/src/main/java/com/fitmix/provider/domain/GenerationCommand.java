package com.fitmix.provider.domain;

import java.util.List;

public record GenerationCommand(
        GenerationPurpose purpose,
        GenerationOperation operation,
        String prompt,
        List<ReferenceImage> referenceImages,
        int count,
        String size,
        String quality,
        GenerationBackground background,
        String provider,
        String model,
        String idempotencyKey
) {
    public GenerationCommand {
        if (purpose == null || operation == null) {
            throw new IllegalArgumentException("purpose and operation are required");
        }
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("prompt is required");
        }
        referenceImages = referenceImages == null ? List.of() : List.copyOf(referenceImages);
        if (count < 1) {
            throw new IllegalArgumentException("count must be positive");
        }
        background = background == null ? GenerationBackground.AUTO : background;
    }
}
