package com.fitmix.auth.application;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class SecureVerificationCodeGenerator implements VerificationCodeGenerator {
    private final SecureRandom secureRandom;

    public SecureVerificationCodeGenerator(SecureRandom secureRandom) {
        this.secureRandom = secureRandom;
    }

    @Override
    public String generate() {
        return "%06d".formatted(secureRandom.nextInt(1_000_000));
    }
}
