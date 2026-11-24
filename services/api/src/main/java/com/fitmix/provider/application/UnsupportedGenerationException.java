package com.fitmix.provider.application;

public class UnsupportedGenerationException extends RuntimeException {
    public UnsupportedGenerationException(String provider, String model) {
        super("Provider %s does not support requested generation with model %s".formatted(provider, model));
    }
}
