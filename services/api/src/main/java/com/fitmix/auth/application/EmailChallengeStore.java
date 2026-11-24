package com.fitmix.auth.application;

import com.fitmix.auth.domain.ChallengeStatus;
import com.fitmix.auth.domain.EmailLoginChallenge;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface EmailChallengeStore {
    Optional<EmailLoginChallenge> findLatestActive(String normalizedEmail);

    Optional<EmailLoginChallenge> findLatestSent(String normalizedEmail);

    long countActiveSince(String normalizedEmail, Instant since);

    void save(EmailLoginChallenge challenge);

    void updateStatus(UUID id, ChallengeStatus status);

    void recordFailedAttempt(UUID id, int maxAttempts);

    boolean consumeIfSent(UUID id, Instant consumedAt);
}
