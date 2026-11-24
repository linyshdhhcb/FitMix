package com.fitmix.auth.api;

public record EmailCodeAcceptedResponse(
        boolean accepted,
        long expiresInSeconds
) {
}
