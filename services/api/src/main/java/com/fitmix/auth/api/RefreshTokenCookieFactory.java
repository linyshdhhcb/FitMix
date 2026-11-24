package com.fitmix.auth.api;

import com.fitmix.auth.config.AuthProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class RefreshTokenCookieFactory {
    private final AuthProperties properties;

    public RefreshTokenCookieFactory(AuthProperties properties) {
        this.properties = properties;
    }

    public String create(String token, Instant expiresAt) {
        return ResponseCookie.from(properties.refreshCookieName(), token)
                .httpOnly(true)
                .secure(properties.secureCookies())
                .sameSite("Lax")
                .path("/api/v1/auth")
                .maxAge(Duration.between(Instant.now(), expiresAt))
                .build()
                .toString();
    }

    public String name() {
        return properties.refreshCookieName();
    }

    public String clear() {
        return ResponseCookie.from(properties.refreshCookieName(), "")
                .httpOnly(true)
                .secure(properties.secureCookies())
                .sameSite("Lax")
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .build()
                .toString();
    }
}
