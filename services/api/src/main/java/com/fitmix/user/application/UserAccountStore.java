package com.fitmix.user.application;

import com.fitmix.user.domain.UserAccount;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountStore {
    UserAccount findOrCreateByEmail(String email, Instant now);

    Optional<UserAccount> findById(UUID id);
}
