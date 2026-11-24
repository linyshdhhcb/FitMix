package com.fitmix.analysis.application;

public record AnalysisImage(byte[] content, String mediaType, String filename) {
    public AnalysisImage {
        content = content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }
}
