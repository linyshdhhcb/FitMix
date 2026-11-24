package com.fitmix.auth.application;

import com.fitmix.auth.config.AuthProperties;
import com.fitmix.auth.domain.ChallengeStatus;
import com.fitmix.auth.domain.EmailLoginChallenge;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class EmailLoginService {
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
            throw new EmailDeliveryException(exception);
        }
        return properties.codeTtl();
    }

    private void enforceRateLimit(String normalizedEmail, Instant now) {
        store.findLatestActive(normalizedEmail).ifPresent(latest -> {
            Instant allowedAt = latest.sentAt().plus(properties.resendCooldown());
            if (allowedAt.isAfter(now)) {
                throw new AuthRateLimitException(Duration.between(now, allowedAt));
            }
        });

        Instant hourStart = now.minus(Duration.ofHours(1));
        if (store.countActiveSince(normalizedEmail, hourStart) >= properties.hourlyLimit()) {
            throw new AuthRateLimitException(Duration.ofHours(1));
        }
    }
}
