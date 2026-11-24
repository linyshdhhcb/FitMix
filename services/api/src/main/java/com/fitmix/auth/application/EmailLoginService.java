package com.fitmix.auth.application;

import com.fitmix.auth.config.AuthProperties;
import com.fitmix.auth.domain.ChallengeStatus;
import com.fitmix.auth.domain.EmailLoginChallenge;
import com.fitmix.common.logging.LogMasking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class EmailLoginService {
    private static final Logger log = LoggerFactory.getLogger(EmailLoginService.class);

    private final EmailChallengeStore store;
    private final EmailCodeSender sender;
    private final VerificationCodeGenerator codeGenerator;
    private final VerificationCodeHasher codeHasher;
    private final AuthProperties properties;
    private final Clock clock;

    public EmailLoginService(
            EmailChallengeStore store,
            EmailCodeSender sender,
            VerificationCodeGenerator codeGenerator,
            VerificationCodeHasher codeHasher,
            AuthProperties properties,
            Clock clock
    ) {
        this.store = store;
        this.sender = sender;
        this.codeGenerator = codeGenerator;
        this.codeHasher = codeHasher;
        this.properties = properties;
        this.clock = clock;
    }

    public Duration requestCode(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        Instant now = clock.instant();
        enforceRateLimit(normalizedEmail, now);

        UUID id = UUID.randomUUID();
        String code = codeGenerator.generate();
        EmailLoginChallenge challenge = new EmailLoginChallenge(
                id,
                normalizedEmail,
                codeHasher.digest(normalizedEmail, id, code),
                ChallengeStatus.PENDING,
                now.plus(properties.codeTtl()),
                0,
                now,
                null
        );
        store.save(challenge);

        try {
            sender.send(normalizedEmail, code);
            store.updateStatus(id, ChallengeStatus.SENT);
        } catch (RuntimeException exception) {
            store.updateStatus(id, ChallengeStatus.DELIVERY_FAILED);
            log.warn("Verification code delivery failed for {} (challenge {}): {}",
                    LogMasking.email(normalizedEmail), id, exception.getClass().getSimpleName());
            throw new EmailDeliveryException(exception);
        }
        log.info("Verification code sent to {} (challenge {}, ttl {})",
                LogMasking.email(normalizedEmail), id, properties.codeTtl());
        return properties.codeTtl();
    }

    private void enforceRateLimit(String normalizedEmail, Instant now) {
        store.findLatestActive(normalizedEmail).ifPresent(latest -> {
            Instant allowedAt = latest.sentAt().plus(properties.resendCooldown());
            if (allowedAt.isAfter(now)) {
                Duration retryAfter = Duration.between(now, allowedAt);
                log.warn("Verification code resend blocked for {} (retry after {}s)",
                        LogMasking.email(normalizedEmail), retryAfter.toSeconds());
                throw new AuthRateLimitException(retryAfter);
            }
        });

        Instant hourStart = now.minus(Duration.ofHours(1));
        if (store.countActiveSince(normalizedEmail, hourStart) >= properties.hourlyLimit()) {
            log.warn("Verification code hourly limit reached for {}", LogMasking.email(normalizedEmail));
            throw new AuthRateLimitException(Duration.ofHours(1));
        }
    }
}
