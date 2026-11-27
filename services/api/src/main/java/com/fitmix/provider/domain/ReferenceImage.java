package com.fitmix.provider.domain;

public record ReferenceImage(
        String objectKey,
        String mediaType,
        ReferenceImageRole role,
        byte[] inlineContent
) {
    public ReferenceImage(String objectKey, String mediaType, ReferenceImageRole role) {
        this(objectKey, mediaType, role, null);
    }

    public static ReferenceImage inline(byte[] content, String mediaType, ReferenceImageRole role) {
        return new ReferenceImage(null, mediaType, role, content);
    }

    public ReferenceImage {
        boolean stored = objectKey != null && !objectKey.isBlank();
        boolean inline = inlineContent != null && inlineContent.length > 0;
        if (stored == inline) {
            throw new IllegalArgumentException("exactly one image source is required");
        }
        inlineContent = inline ? inlineContent.clone() : null;
        if (mediaType == null || mediaType.isBlank()) {
            throw new IllegalArgumentException("mediaType is required");
        }
        if (role == null) {
            throw new IllegalArgumentException("role is required");
        }
    }

    @Override
    public byte[] inlineContent() {
        return inlineContent == null ? null : inlineContent.clone();
    }
}
