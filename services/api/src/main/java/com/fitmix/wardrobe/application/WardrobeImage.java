package com.fitmix.wardrobe.application;

public record WardrobeImage(byte[] content, String mediaType, String filename) {
    public WardrobeImage {
        content = content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }
}
