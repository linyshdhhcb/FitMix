package com.fitmix.auth.application;

import com.fitmix.auth.domain.ChallengeStatus;
import com.fitmix.auth.domain.EmailLoginChallenge;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface EmailChallengeStore {
    Optional<EmailLoginChallenge> findLatestActive(String normalizedEmail);

    long countActiveSince(String normalizedEmail, Instant since);

    void save(EmailLoginChallenge challenge);

    void updateStatus(UUID id, ChallengeStatus status);
}
