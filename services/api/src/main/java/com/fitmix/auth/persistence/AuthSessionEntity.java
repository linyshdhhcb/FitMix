package com.fitmix.auth.persistence;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;
import java.util.UUID;

@TableName("auth_session")
public class AuthSessionEntity {
    @TableId
    private UUID id;
    private UUID userId;
    private String refreshTokenDigest;
    private String previousRefreshTokenDigest;
    private String clientType;
    private String deviceName;
    private Instant createdAt;
    private Instant lastUsedAt;
    private Instant expiresAt;
    private Instant revokedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getRefreshTokenDigest() { return refreshTokenDigest; }
    public void setRefreshTokenDigest(String refreshTokenDigest) { this.refreshTokenDigest = refreshTokenDigest; }
    public String getPreviousRefreshTokenDigest() { return previousRefreshTokenDigest; }
    public void setPreviousRefreshTokenDigest(String previousRefreshTokenDigest) { this.previousRefreshTokenDigest = previousRefreshTokenDigest; }
    public String getClientType() { return clientType; }
    public void setClientType(String clientType) { this.clientType = clientType; }
    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getLastUsedAt() { return lastUsedAt; }
    public void setLastUsedAt(Instant lastUsedAt) { this.lastUsedAt = lastUsedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }
}
