package com.fitmix.auth.application;

import java.time.Instant;

public record IssuedAccessToken(String value, Instant expiresAt) {
}
