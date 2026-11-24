package com.fitmix.provider.domain;

public record GeneratedImage(byte[] content, String mediaType) {
    public GeneratedImage {
        content = content == null ? new byte[0] : content.clone();
        if (content.length == 0) {
            throw new IllegalArgumentException("generated image content is required");
        }
        if (mediaType == null || mediaType.isBlank()) {
            throw new IllegalArgumentException("mediaType is required");
        }
    }

    @Override
    public byte[] content() {
        return content.clone();
    }
}
