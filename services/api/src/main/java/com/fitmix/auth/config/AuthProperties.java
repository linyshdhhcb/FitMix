package com.fitmix.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("fitmix.auth")
public record AuthProperties(
        Duration codeTtl,
        Duration resendCooldown,
        int hourlyLimit,
        int maxVerificationAttempts,
        String codePepper,
        String mailFrom,
        Duration accessTokenTtl,
        Duration refreshTokenTtl,
        String jwtIssuer,
        String jwtSecret,
        String refreshTokenPepper,
        String refreshCookieName,
        boolean secureCookies
) {
}
