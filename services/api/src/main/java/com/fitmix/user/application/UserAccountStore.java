package com.fitmix.user.application;

import com.fitmix.user.domain.UserAccount;

import java.time.Instant;

public interface UserAccountStore {
    UserAccount findOrCreateByEmail(String email, Instant now);
}
