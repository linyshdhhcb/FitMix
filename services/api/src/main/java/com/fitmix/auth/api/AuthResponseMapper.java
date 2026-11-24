package com.fitmix.auth.api;

import com.fitmix.auth.application.AuthenticationResult;
import com.fitmix.auth.domain.AuthClientType;

import java.time.Duration;
import java.time.Instant;

final class AuthResponseMapper {
    private AuthResponseMapper() {
    }

    static AuthTokenResponse toResponse(AuthenticationResult result) {
        long expiresIn = Math.max(1, Duration.between(Instant.now(), result.accessTokenExpiresAt()).toSeconds());
        String refreshToken = result.clientType() == AuthClientType.WEB ? null : result.refreshToken();
        return new AuthTokenResponse(
                result.accessToken(),
                "Bearer",
                expiresIn,
                refreshToken,
                new AuthenticatedUserResponse(result.user().id(), result.user().email())
        );
    }
}
