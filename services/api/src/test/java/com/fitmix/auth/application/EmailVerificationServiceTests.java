package com.fitmix.auth.application;

import com.fitmix.auth.config.AuthProperties;
import com.fitmix.auth.domain.ChallengeStatus;
import com.fitmix.auth.domain.EmailLoginChallenge;
import com.fitmix.user.application.UserAccountStore;
import com.fitmix.user.domain.UserAccount;
import com.fitmix.user.domain.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EmailVerificationServiceTests {
    private static final Instant NOW = Instant.parse("2026-11-24T10:00:00Z");
    private static final String EMAIL = "user@example.com";
    private static final String CODE = "123456";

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
    private final VerificationCodeHasher hasher = new VerificationCodeHasher(properties);
    private final InMemoryChallengeStore challengeStore = new InMemoryChallengeStore();
    private final RecordingUserStore userStore = new RecordingUserStore();
    private final EmailVerificationService service = new EmailVerificationService(
            challengeStore,
            userStore,
            hasher,
            properties,
            Clock.fixed(NOW, ZoneOffset.UTC)
    );

    @BeforeEach
    void setUpChallenge() {
        UUID id = UUID.randomUUID();
        challengeStore.challenge = new EmailLoginChallenge(
                id,
                EMAIL,
                hasher.digest(EMAIL, id, CODE),
                ChallengeStatus.SENT,
                NOW.plus(Duration.ofMinutes(10)),
                0,
                NOW.minusSeconds(5),
                null
        );
    }

    @Test
    void consumesCodeAndCreatesNormalizedUser() {
        UserAccount user = service.verify(" USER@Example.com ", CODE);

        assertEquals(EMAIL, user.email());
        assertEquals(ChallengeStatus.CONSUMED, challengeStore.challenge.status());
        assertEquals(1, userStore.calls);
    }

    @Test
    void recordsFailedAttemptWithoutCreatingUser() {
        assertThrows(InvalidVerificationCodeException.class, () -> service.verify(EMAIL, "000000"));

        assertEquals(1, challengeStore.challenge.attempts());
        assertEquals(0, userStore.calls);
    }

    @Test
    void expiresStaleCode() {
        EmailLoginChallenge current = challengeStore.challenge;
        challengeStore.challenge = new EmailLoginChallenge(
                current.id(), current.normalizedEmail(), current.codeDigest(), current.status(),
                NOW, current.attempts(), current.sentAt(), null
        );

        assertThrows(InvalidVerificationCodeException.class, () -> service.verify(EMAIL, CODE));

        assertEquals(ChallengeStatus.EXPIRED, challengeStore.challenge.status());
        assertEquals(0, userStore.calls);
    }

    private static final class RecordingUserStore implements UserAccountStore {
        private int calls;

        @Override
        public UserAccount findOrCreateByEmail(String email, Instant now) {
            calls++;
            return new UserAccount(UUID.randomUUID(), email, UserStatus.ACTIVE, now, now);
        }

        @Override
        public Optional<UserAccount> findById(UUID id) {
            return Optional.empty();
        }
    }

    private static final class InMemoryChallengeStore implements EmailChallengeStore {
        private EmailLoginChallenge challenge;

        @Override
        public Optional<EmailLoginChallenge> findLatestActive(String normalizedEmail) {
            return Optional.ofNullable(challenge);
        }

        @Override
        public Optional<EmailLoginChallenge> findLatestSent(String normalizedEmail) {
            if (challenge != null
                    && challenge.normalizedEmail().equals(normalizedEmail)
                    && challenge.status() == ChallengeStatus.SENT) {
                return Optional.of(challenge);
            }
            return Optional.empty();
        }

        @Override
        public long countActiveSince(String normalizedEmail, Instant since) {
            return 0;
        }

        @Override
        public void save(EmailLoginChallenge challenge) {
            this.challenge = challenge;
        }

        @Override
        public void updateStatus(UUID id, ChallengeStatus status) {
            challenge = new EmailLoginChallenge(
                    challenge.id(), challenge.normalizedEmail(), challenge.codeDigest(), status,
                    challenge.expiresAt(), challenge.attempts(), challenge.sentAt(), challenge.consumedAt()
            );
        }

        @Override
        public void recordFailedAttempt(UUID id, int maxAttempts) {
            int attempts = challenge.attempts() + 1;
            ChallengeStatus status = attempts >= maxAttempts ? ChallengeStatus.LOCKED : challenge.status();
            challenge = new EmailLoginChallenge(
                    challenge.id(), challenge.normalizedEmail(), challenge.codeDigest(), status,
                    challenge.expiresAt(), attempts, challenge.sentAt(), challenge.consumedAt()
            );
        }

        @Override
        public boolean consumeIfSent(UUID id, Instant consumedAt) {
            if (challenge.status() != ChallengeStatus.SENT) {
                return false;
            }
            challenge = new EmailLoginChallenge(
                    challenge.id(), challenge.normalizedEmail(), challenge.codeDigest(), ChallengeStatus.CONSUMED,
                    challenge.expiresAt(), challenge.attempts(), challenge.sentAt(), consumedAt
            );
            return true;
        }
    }
}
