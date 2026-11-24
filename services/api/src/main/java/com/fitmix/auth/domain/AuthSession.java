package com.fitmix.auth.domain;

import java.time.Instant;
import java.util.UUID;

public record AuthSession(
        UUID id,
        UUID userId,
        String refreshTokenDigest,
        String previousRefreshTokenDigest,
        AuthClientType clientType,
        String deviceName,
        Instant createdAt,
        Instant lastUsedAt,
        Instant expiresAt,
        Instant revokedAt
) {
}
