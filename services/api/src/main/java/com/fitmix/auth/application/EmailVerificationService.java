package com.fitmix.auth.application;

import com.fitmix.auth.config.AuthProperties;
import com.fitmix.auth.domain.ChallengeStatus;
import com.fitmix.auth.domain.EmailLoginChallenge;
import com.fitmix.common.logging.LogMasking;
import com.fitmix.user.application.UserAccountStore;
import com.fitmix.user.domain.UserAccount;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

@Service
public class EmailVerificationService {
    private static final Logger log = LoggerFactory.getLogger(EmailVerificationService.class);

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
        EmailLoginChallenge challenge = challengeStore.findLatestSent(normalizedEmail).orElse(null);
        if (challenge == null) {
            log.warn("Verification rejected for {}: no active challenge", LogMasking.email(normalizedEmail));
            throw new InvalidVerificationCodeException();
        }

        if (!challenge.expiresAt().isAfter(now)) {
            challengeStore.updateStatus(challenge.id(), ChallengeStatus.EXPIRED);
            log.warn("Verification code expired for {} (challenge {})",
                    LogMasking.email(normalizedEmail), challenge.id());
            throw new InvalidVerificationCodeException();
        }

        String actualDigest = codeHasher.digest(normalizedEmail, challenge.id(), code);
        if (!constantTimeEquals(challenge.codeDigest(), actualDigest)) {
            challengeStore.recordFailedAttempt(challenge.id(), properties.maxVerificationAttempts());
            log.warn("Verification code mismatch for {} (challenge {})",
                    LogMasking.email(normalizedEmail), challenge.id());
            throw new InvalidVerificationCodeException();
        }

        if (!challengeStore.consumeIfSent(challenge.id(), now)) {
            log.warn("Verification code already consumed for {} (challenge {})",
                    LogMasking.email(normalizedEmail), challenge.id());
            throw new InvalidVerificationCodeException();
        }
        UserAccount user = userAccountStore.findOrCreateByEmail(normalizedEmail, now);
        log.info("Email verified for {} (user {})", LogMasking.email(normalizedEmail), user.id());
        return user;
    }

    private boolean constantTimeEquals(String expected, String actual) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.US_ASCII),
                actual.getBytes(StandardCharsets.US_ASCII)
        );
    }
}
