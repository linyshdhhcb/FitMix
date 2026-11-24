package com.fitmix.auth.persistence;

import com.fitmix.auth.application.EmailChallengeStore;
import com.fitmix.auth.domain.ChallengeStatus;
import com.fitmix.auth.domain.EmailLoginChallenge;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MyBatisEmailChallengeStore implements EmailChallengeStore {
    private final EmailLoginChallengeMapper mapper;

    public MyBatisEmailChallengeStore(EmailLoginChallengeMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<EmailLoginChallenge> findLatestActive(String normalizedEmail) {
        return Optional.ofNullable(mapper.findLatestActive(normalizedEmail)).map(this::toDomain);
    }

    @Override
    public Optional<EmailLoginChallenge> findLatestSent(String normalizedEmail) {
        return Optional.ofNullable(mapper.findLatestSent(normalizedEmail)).map(this::toDomain);
    }

    @Override
    public long countActiveSince(String normalizedEmail, Instant since) {
        return mapper.countActiveSince(normalizedEmail, since);
    }

    @Override
    public void save(EmailLoginChallenge challenge) {
        mapper.insert(toEntity(challenge));
    }

    @Override
    public void updateStatus(UUID id, ChallengeStatus status) {
        mapper.updateStatus(id, status.name());
    }

    @Override
    public void recordFailedAttempt(UUID id, int maxAttempts) {
        mapper.recordFailedAttempt(id, maxAttempts);
    }

    @Override
    public boolean consumeIfSent(UUID id, Instant consumedAt) {
        return mapper.consumeIfSent(id, consumedAt) == 1;
    }

    private EmailLoginChallenge toDomain(EmailLoginChallengeEntity entity) {
        return new EmailLoginChallenge(
                entity.getId(),
                entity.getNormalizedEmail(),
                entity.getCodeDigest(),
                ChallengeStatus.valueOf(entity.getStatus()),
                entity.getExpiresAt(),
                entity.getAttempts(),
                entity.getSentAt(),
                entity.getConsumedAt()
        );
    }

    private EmailLoginChallengeEntity toEntity(EmailLoginChallenge challenge) {
        EmailLoginChallengeEntity entity = new EmailLoginChallengeEntity();
        entity.setId(challenge.id());
        entity.setNormalizedEmail(challenge.normalizedEmail());
        entity.setCodeDigest(challenge.codeDigest());
        entity.setStatus(challenge.status().name());
        entity.setExpiresAt(challenge.expiresAt());
        entity.setAttempts(challenge.attempts());
        entity.setSentAt(challenge.sentAt());
        entity.setConsumedAt(challenge.consumedAt());
        return entity;
    }
}
