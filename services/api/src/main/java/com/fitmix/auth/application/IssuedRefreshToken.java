package com.fitmix.auth.application;

import com.fitmix.auth.domain.AuthClientType;

import java.time.Instant;
import java.util.UUID;

public record IssuedRefreshToken(
        UUID sessionId,
        UUID userId,
        AuthClientType clientType,
        String value,
        Instant expiresAt
) {
}
