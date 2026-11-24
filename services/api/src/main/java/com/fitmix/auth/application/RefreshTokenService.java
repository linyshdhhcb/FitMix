package com.fitmix.auth.application;

import com.fitmix.auth.config.AuthProperties;
import com.fitmix.auth.domain.AuthClientType;
import com.fitmix.auth.domain.AuthSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {
    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int SECRET_BYTES = 32;

    private final AuthSessionStore store;
    private final AuthProperties properties;
    private final SecureRandom secureRandom;
    private final Clock clock;
    private final byte[] pepper;

    public RefreshTokenService(
            AuthSessionStore store,
            AuthProperties properties,
            SecureRandom secureRandom,
            Clock clock
    ) {
        if (properties.refreshTokenPepper() == null || properties.refreshTokenPepper().isBlank()) {
            throw new IllegalStateException("fitmix.auth.refresh-token-pepper must be configured");
        }
        this.store = store;
        this.properties = properties;
        this.secureRandom = secureRandom;
        this.clock = clock;
        this.pepper = properties.refreshTokenPepper().getBytes(StandardCharsets.UTF_8);
    }

    public IssuedRefreshToken create(UUID userId, AuthClientType clientType, String deviceName) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(properties.refreshTokenTtl());
        UUID sessionId = UUID.randomUUID();
        String secret = newSecret();
        store.save(new AuthSession(
                sessionId, userId, digest(sessionId, secret), null, clientType, deviceName,
                now, now, expiresAt, null
        ));
        return new IssuedRefreshToken(sessionId, userId, clientType, format(sessionId, secret), expiresAt);
    }

    public IssuedRefreshToken rotate(String token) {
        ParsedRefreshToken parsed = parse(token);
        AuthSession session = store.findById(parsed.sessionId())
                .orElseThrow(InvalidRefreshTokenException::new);
        Instant now = clock.instant();
        if (session.revokedAt() != null || !session.expiresAt().isAfter(now)) {
            throw new InvalidRefreshTokenException();
        }

        String presentedDigest = digest(session.id(), parsed.secret());
        if (session.previousRefreshTokenDigest() != null
                && constantTimeEquals(session.previousRefreshTokenDigest(), presentedDigest)) {
            store.revoke(session.id(), now);
            log.warn("Refresh token reuse detected for session {}; session revoked", session.id());
            throw new InvalidRefreshTokenException();
        }
        if (!constantTimeEquals(session.refreshTokenDigest(), presentedDigest)) {
            log.debug("Refresh token rejected for session {}", session.id());
            throw new InvalidRefreshTokenException();
        }

        String newSecret = newSecret();
        String newDigest = digest(session.id(), newSecret);
        Instant expiresAt = now.plus(properties.refreshTokenTtl());
        if (!store.rotate(session.id(), presentedDigest, newDigest, now, expiresAt)) {
            throw new InvalidRefreshTokenException();
        }
        return new IssuedRefreshToken(
                session.id(), session.userId(), session.clientType(),
                format(session.id(), newSecret), expiresAt
        );
    }

    public void revoke(String token) {
        ParsedRefreshToken parsed = parse(token);
        AuthSession session = store.findById(parsed.sessionId())
                .orElseThrow(InvalidRefreshTokenException::new);
        String presentedDigest = digest(session.id(), parsed.secret());
        boolean currentMatches = constantTimeEquals(session.refreshTokenDigest(), presentedDigest);
        boolean previousMatches = session.previousRefreshTokenDigest() != null
                && constantTimeEquals(session.previousRefreshTokenDigest(), presentedDigest);
        if (!currentMatches && !previousMatches) {
            throw new InvalidRefreshTokenException();
        }
        store.revoke(parsed.sessionId(), clock.instant());
        log.debug("Refresh session {} revoked", parsed.sessionId());
    }

    private String newSecret() {
        byte[] value = new byte[SECRET_BYTES];
        secureRandom.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private String digest(UUID sessionId, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(pepper, HMAC_ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal((sessionId + ":" + secret).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to hash refresh token", exception);
        }
    }

    private ParsedRefreshToken parse(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidRefreshTokenException();
        }
        int separator = token.indexOf('.');
        if (separator <= 0 || separator == token.length() - 1) {
            throw new InvalidRefreshTokenException();
        }
        try {
            return new ParsedRefreshToken(UUID.fromString(token.substring(0, separator)), token.substring(separator + 1));
        } catch (IllegalArgumentException exception) {
            throw new InvalidRefreshTokenException();
        }
    }

    private boolean constantTimeEquals(String expected, String actual) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.US_ASCII),
                actual.getBytes(StandardCharsets.US_ASCII)
        );
    }

    private String format(UUID sessionId, String secret) {
        return sessionId + "." + secret;
    }

    private record ParsedRefreshToken(UUID sessionId, String secret) {
    }
}
