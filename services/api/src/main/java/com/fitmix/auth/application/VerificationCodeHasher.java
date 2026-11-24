package com.fitmix.auth.application;

import com.fitmix.auth.config.AuthProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import java.util.UUID;

@Component
public class VerificationCodeHasher {
    private static final String ALGORITHM = "HmacSHA256";

    private final byte[] pepper;

    public VerificationCodeHasher(AuthProperties properties) {
        if (properties.codePepper() == null || properties.codePepper().isBlank()) {
            throw new IllegalStateException("fitmix.auth.code-pepper must be configured");
        }
        this.pepper = properties.codePepper().getBytes(StandardCharsets.UTF_8);
    }

    public String digest(String normalizedEmail, UUID challengeId, String code) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(pepper, ALGORITHM));
            String value = normalizedEmail + ":" + challengeId + ":" + code;
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to hash verification code", exception);
        }
    }
}
