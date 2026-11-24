package com.fitmix.provider.application;

public class ProviderNotAvailableException extends RuntimeException {
    public ProviderNotAvailableException(String provider) {
        super("Image provider is not available: " + provider);
    }
}
