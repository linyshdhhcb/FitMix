package com.fitmix.provider.domain;

public record ReferenceImage(
        String objectKey,
        String mediaType,
        ReferenceImageRole role
) {
    public ReferenceImage {
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey is required");
        }
        if (mediaType == null || mediaType.isBlank()) {
            throw new IllegalArgumentException("mediaType is required");
        }
        if (role == null) {
            throw new IllegalArgumentException("role is required");
        }
    }
}
