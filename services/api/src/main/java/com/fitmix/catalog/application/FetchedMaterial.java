package com.fitmix.catalog.application;

public record FetchedMaterial(String filename, String mediaType, byte[] content) {
    public FetchedMaterial {
        content = content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }
}
