package com.fitmix.auth.application;

import com.fitmix.auth.config.AuthProperties;
import com.fitmix.auth.domain.ChallengeStatus;
import com.fitmix.auth.domain.EmailLoginChallenge;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EmailLoginServiceTests {
    private static final Instant NOW = Instant.parse("2026-11-24T10:00:00Z");

    private final InMemoryStore store = new InMemoryStore();
    private final RecordingSender sender = new RecordingSender();
    private final AuthProperties properties = new AuthProperties(
            Duration.ofMinutes(10),
            Duration.ofMinutes(1),
            5,
            5,
            "test-pepper",
            "no-reply@fitmix.test",
            Duration.ofMinutes(15),
            Duration.ofDays(30),
            "fitmix-test",
            "test-only-jwt-secret-with-at-least-32-bytes",
            "refresh-token-pepper",
            "fitmix_refresh_token",
            false
    );
    private final EmailLoginService service = new EmailLoginService(
            store,
            sender,
            () -> "123456",
            new VerificationCodeHasher(properties),
            properties,
            Clock.fixed(NOW, ZoneOffset.UTC)
    );

    @Test
    void storesOnlyDigestAndSendsNormalizedEmail() {
        Duration ttl = service.requestCode("  USER@Example.COM ");

        EmailLoginChallenge challenge = store.challenges.getFirst();
        assertEquals(Duration.ofMinutes(10), ttl);
        assertEquals("user@example.com", challenge.normalizedEmail());
        assertEquals(ChallengeStatus.SENT, challenge.status());
        assertNotEquals("123456", challenge.codeDigest());
        assertEquals("user@example.com", sender.email);
        assertEquals("123456", sender.code);
    }

    @Test
    void rejectsRequestDuringCooldown() {
        service.requestCode("user@example.com");

        assertThrows(AuthRateLimitException.class, () -> service.requestCode("USER@example.com"));
        assertEquals(1, sender.calls);
    }

    private static final class RecordingSender implements EmailCodeSender {
        private String email;
        private String code;
        private int calls;

        @Override
        public void send(String email, String code) {
            this.email = email;
            this.code = code;
            this.calls++;
        }
    }

    private static final class InMemoryStore implements EmailChallengeStore {
        private final List<EmailLoginChallenge> challenges = new ArrayList<>();

        @Override
        public Optional<EmailLoginChallenge> findLatestActive(String normalizedEmail) {
            return challenges.stream()
                    .filter(challenge -> challenge.normalizedEmail().equals(normalizedEmail))
                    .filter(challenge -> challenge.status() == ChallengeStatus.PENDING
                            || challenge.status() == ChallengeStatus.SENT)
                    .reduce((first, second) -> second);
        }

        @Override
        public Optional<EmailLoginChallenge> findLatestSent(String normalizedEmail) {
            return challenges.stream()
                    .filter(challenge -> challenge.normalizedEmail().equals(normalizedEmail))
                    .filter(challenge -> challenge.status() == ChallengeStatus.SENT)
                    .reduce((first, second) -> second);
        }

        @Override
        public long countActiveSince(String normalizedEmail, Instant since) {
            return challenges.stream()
                    .filter(challenge -> challenge.normalizedEmail().equals(normalizedEmail))
                    .filter(challenge -> !challenge.sentAt().isBefore(since))
                    .filter(challenge -> challenge.status() == ChallengeStatus.PENDING
                            || challenge.status() == ChallengeStatus.SENT)
                    .count();
        }

        @Override
        public void save(EmailLoginChallenge challenge) {
            challenges.add(challenge);
        }

        @Override
        public void updateStatus(UUID id, ChallengeStatus status) {
            for (int index = 0; index < challenges.size(); index++) {
                EmailLoginChallenge challenge = challenges.get(index);
                if (challenge.id().equals(id)) {
                    challenges.set(index, challenge.withStatus(status));
                    return;
                }
            }
        }

        @Override
        public void recordFailedAttempt(UUID id, int maxAttempts) {
        }

        @Override
        public boolean consumeIfSent(UUID id, Instant consumedAt) {
            return false;
        }
    }
}
