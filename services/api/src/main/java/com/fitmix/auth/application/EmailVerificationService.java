package com.fitmix.auth.application;

import com.fitmix.auth.config.AuthProperties;
import com.fitmix.auth.domain.ChallengeStatus;
import com.fitmix.auth.domain.EmailLoginChallenge;
import com.fitmix.user.application.UserAccountStore;
import com.fitmix.user.domain.UserAccount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
public class EmailVerificationService {
    private final EmailChallengeStore challengeStore;
    private final UserAccountStore userAccountStore;
    private final VerificationCodeHasher codeHasher;
    private final AuthProperties properties;
    private final Clock clock;

    public EmailVerificationService(
            EmailChallengeStore challengeStore,
            UserAccountStore userAccountStore,
            VerificationCodeHasher codeHasher,
            AuthProperties properties,
            Clock clock
    ) {
        this.challengeStore = challengeStore;
        this.userAccountStore = userAccountStore;
        this.codeHasher = codeHasher;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = InvalidVerificationCodeException.class)
    public UserAccount verify(String email, String code) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        Instant now = clock.instant();
        EmailLoginChallenge challenge = challengeStore.findLatestSent(normalizedEmail)
                .orElseThrow(InvalidVerificationCodeException::new);

        if (!challenge.expiresAt().isAfter(now)) {
            challengeStore.updateStatus(challenge.id(), ChallengeStatus.EXPIRED);
            throw new InvalidVerificationCodeException();
        }

        String actualDigest = codeHasher.digest(normalizedEmail, challenge.id(), code);
        if (!constantTimeEquals(challenge.codeDigest(), actualDigest)) {
            challengeStore.recordFailedAttempt(challenge.id(), properties.maxVerificationAttempts());
            throw new InvalidVerificationCodeException();
        }

        if (!challengeStore.consumeIfSent(challenge.id(), now)) {
            throw new InvalidVerificationCodeException();
        }
        return userAccountStore.findOrCreateByEmail(normalizedEmail, now);
    }

    private boolean constantTimeEquals(String expected, String actual) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.US_ASCII),
                actual.getBytes(StandardCharsets.US_ASCII)
        );
    }
}
