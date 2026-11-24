package com.fitmix.auth.persistence;

import com.fitmix.auth.application.AuthSessionStore;
import com.fitmix.auth.domain.AuthClientType;
import com.fitmix.auth.domain.AuthSession;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MyBatisAuthSessionStore implements AuthSessionStore {
    private final AuthSessionMapper mapper;

    public MyBatisAuthSessionStore(AuthSessionMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(AuthSession session) {
        AuthSessionEntity entity = new AuthSessionEntity();
        entity.setId(session.id());
        entity.setUserId(session.userId());
        entity.setRefreshTokenDigest(session.refreshTokenDigest());
        entity.setPreviousRefreshTokenDigest(session.previousRefreshTokenDigest());
        entity.setClientType(session.clientType().name());
        entity.setDeviceName(session.deviceName());
        entity.setCreatedAt(session.createdAt());
        entity.setLastUsedAt(session.lastUsedAt());
        entity.setExpiresAt(session.expiresAt());
        entity.setRevokedAt(session.revokedAt());
        mapper.insert(entity);
    }

    @Override
    public Optional<AuthSession> findById(UUID id) {
        return Optional.ofNullable(mapper.findById(id)).map(this::toDomain);
    }

    @Override
    public boolean rotate(UUID id, String expectedDigest, String newDigest, Instant now, Instant expiresAt) {
        return mapper.rotate(id, expectedDigest, newDigest, now, expiresAt) == 1;
    }

    @Override
    public void revoke(UUID id, Instant revokedAt) {
        mapper.revoke(id, revokedAt);
    }

    private AuthSession toDomain(AuthSessionEntity entity) {
        return new AuthSession(
                entity.getId(), entity.getUserId(), entity.getRefreshTokenDigest(),
                entity.getPreviousRefreshTokenDigest(), AuthClientType.valueOf(entity.getClientType()),
                entity.getDeviceName(), entity.getCreatedAt(), entity.getLastUsedAt(),
                entity.getExpiresAt(), entity.getRevokedAt()
        );
    }
}
