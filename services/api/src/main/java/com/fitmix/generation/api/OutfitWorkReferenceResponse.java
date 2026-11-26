package com.fitmix.generation.api;

public record OutfitWorkReferenceResponse(
        String role,
        String filename,
        String mediaType,
        long sizeBytes,
        String imageUrl
) { }
