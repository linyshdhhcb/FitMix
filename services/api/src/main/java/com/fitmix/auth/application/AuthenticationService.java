package com.fitmix.auth.application;

import com.fitmix.auth.domain.AuthClientType;
import com.fitmix.user.application.UserAccountStore;
import com.fitmix.user.domain.UserAccount;
import com.fitmix.user.domain.UserStatus;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {
    private final EmailVerificationService verificationService;
    private final UserAccountStore userAccountStore;
    private final AccessTokenService accessTokenService;
    private final RefreshTokenService refreshTokenService;

    public AuthenticationService(
            EmailVerificationService verificationService,
            UserAccountStore userAccountStore,
            AccessTokenService accessTokenService,
            RefreshTokenService refreshTokenService
    ) {
        this.verificationService = verificationService;
        this.userAccountStore = userAccountStore;
        this.accessTokenService = accessTokenService;
        this.refreshTokenService = refreshTokenService;
    }

    public AuthenticationResult login(
            String email,
            String code,
            AuthClientType clientType,
            String deviceName
    ) {
        UserAccount user = verificationService.verify(email, code);
        return issue(user, refreshTokenService.create(user.id(), clientType, deviceName));
    }

    public AuthenticationResult refresh(String refreshToken) {
        IssuedRefreshToken rotated = refreshTokenService.rotate(refreshToken);
        UserAccount user = userAccountStore.findById(rotated.userId())
                .filter(account -> account.status() == UserStatus.ACTIVE)
                .orElseThrow(InvalidRefreshTokenException::new);
        return issue(user, rotated);
    }

    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    private AuthenticationResult issue(UserAccount user, IssuedRefreshToken refreshToken) {
        IssuedAccessToken accessToken = accessTokenService.issue(user);
        return new AuthenticationResult(
                user,
                accessToken.value(),
                accessToken.expiresAt(),
                refreshToken.value(),
                refreshToken.expiresAt(),
                refreshToken.clientType()
        );
    }
}
