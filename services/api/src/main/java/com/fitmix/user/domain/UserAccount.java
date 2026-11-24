package com.fitmix.user.domain;

import java.time.Instant;
import java.util.UUID;

public record UserAccount(
        UUID id,
        String email,
        UserStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
