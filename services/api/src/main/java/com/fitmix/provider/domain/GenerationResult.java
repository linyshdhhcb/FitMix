package com.fitmix.provider.domain;

import java.util.List;

public record GenerationResult(
        String provider,
        String model,
        List<GeneratedImage> images,
        String providerRequestId
) {
    public GenerationResult {
        images = List.copyOf(images);
        if (images.isEmpty()) {
            throw new IllegalArgumentException("at least one generated image is required");
        }
    }
}
