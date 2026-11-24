package com.fitmix.auth.application;

import com.fitmix.auth.domain.AuthSession;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AuthSessionStore {
    void save(AuthSession session);

    Optional<AuthSession> findById(UUID id);

    boolean rotate(UUID id, String expectedDigest, String newDigest, Instant now, Instant expiresAt);

    void revoke(UUID id, Instant revokedAt);
}
