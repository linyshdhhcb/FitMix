package com.fitmix.auth.application;

import com.fitmix.auth.domain.AuthClientType;
import com.fitmix.user.domain.UserAccount;

import java.time.Instant;

public record AuthenticationResult(
        UserAccount user,
        String accessToken,
        Instant accessTokenExpiresAt,
        String refreshToken,
        Instant refreshTokenExpiresAt,
        AuthClientType clientType
) {
}
