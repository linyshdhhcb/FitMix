package com.fitmix.auth.application;

import java.time.Duration;

public class AuthRateLimitException extends RuntimeException {
    private final Duration retryAfter;

    public AuthRateLimitException(Duration retryAfter) {
        super("Too many verification-code requests");
        this.retryAfter = retryAfter;
    }

    public Duration retryAfter() {
        return retryAfter;
    }
}
