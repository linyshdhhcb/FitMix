package com.fitmix.auth.api;

public record AuthTokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String refreshToken,
        AuthenticatedUserResponse user
) {
}
