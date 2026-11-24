package com.fitmix.auth.application;

import com.fitmix.auth.config.AuthProperties;
import com.fitmix.auth.domain.AuthClientType;
import com.fitmix.auth.domain.AuthSession;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RefreshTokenServiceTests {
    private static final Instant NOW = Instant.parse("2026-11-24T10:00:00Z");

    private final InMemorySessionStore store = new InMemorySessionStore();
    private final RefreshTokenService service = new RefreshTokenService(
            store,
            properties(),
            new SecureRandom(),
            Clock.fixed(NOW, ZoneOffset.UTC)
    );

    @Test
    void storesDigestAndRotatesRefreshToken() {
        IssuedRefreshToken first = service.create(UUID.randomUUID(), AuthClientType.NATIVE, "Android phone");

        assertNotNull(store.session);
        assertNotEquals(first.value(), store.session.refreshTokenDigest());

        IssuedRefreshToken rotated = service.rotate(first.value());

        assertEquals(first.sessionId(), rotated.sessionId());
        assertNotEquals(first.value(), rotated.value());
        assertNotNull(store.session.previousRefreshTokenDigest());
    }

    @Test
    void revokesSessionWhenPreviousTokenIsReplayed() {
        IssuedRefreshToken first = service.create(UUID.randomUUID(), AuthClientType.WEB, "Browser");
        service.rotate(first.value());

        assertThrows(InvalidRefreshTokenException.class, () -> service.rotate(first.value()));
        assertNotNull(store.session.revokedAt());
    }

    private AuthProperties properties() {
        return new AuthProperties(
                Duration.ofMinutes(10), Duration.ofMinutes(1), 5, 5,
                "code-pepper", "no-reply@fitmix.test",
                Duration.ofMinutes(15), Duration.ofDays(30), "fitmix-test",
                "test-only-jwt-secret-with-at-least-32-bytes",
                "refresh-token-pepper", "fitmix_refresh_token", false
        );
    }

    private static final class InMemorySessionStore implements AuthSessionStore {
        private AuthSession session;

        @Override
        public void save(AuthSession session) {
            this.session = session;
        }

        @Override
        public Optional<AuthSession> findById(UUID id) {
            return Optional.ofNullable(session).filter(value -> value.id().equals(id));
        }

        @Override
        public boolean rotate(UUID id, String expectedDigest, String newDigest, Instant now, Instant expiresAt) {
            if (session == null || !session.refreshTokenDigest().equals(expectedDigest) || session.revokedAt() != null) {
                return false;
            }
            session = new AuthSession(
                    session.id(), session.userId(), newDigest, session.refreshTokenDigest(),
                    session.clientType(), session.deviceName(), session.createdAt(), now, expiresAt, null
            );
            return true;
        }

        @Override
        public void revoke(UUID id, Instant revokedAt) {
            if (session != null && session.id().equals(id)) {
                session = new AuthSession(
                        session.id(), session.userId(), session.refreshTokenDigest(),
                        session.previousRefreshTokenDigest(), session.clientType(), session.deviceName(),
                        session.createdAt(), session.lastUsedAt(), session.expiresAt(), revokedAt
                );
            }
        }
    }
}
