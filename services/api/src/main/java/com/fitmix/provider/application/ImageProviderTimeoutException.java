package com.fitmix.provider.application;

public class ImageProviderTimeoutException extends RuntimeException {
    public ImageProviderTimeoutException(Throwable cause) {
        super("Image provider did not respond in time", cause);
    }
}
