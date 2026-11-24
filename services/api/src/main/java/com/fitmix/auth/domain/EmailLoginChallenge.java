package com.fitmix.auth.domain;

import java.time.Instant;
import java.util.UUID;

public record EmailLoginChallenge(
        UUID id,
        String normalizedEmail,
        String codeDigest,
        ChallengeStatus status,
        Instant expiresAt,
        int attempts,
        Instant sentAt,
        Instant consumedAt
) {
    public EmailLoginChallenge withStatus(ChallengeStatus newStatus) {
        return new EmailLoginChallenge(
                id,
                normalizedEmail,
                codeDigest,
                newStatus,
                expiresAt,
                attempts,
                sentAt,
                consumedAt
        );
    }
}
