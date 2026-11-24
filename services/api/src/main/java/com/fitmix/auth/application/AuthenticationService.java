package com.fitmix.auth.application;

import com.fitmix.auth.domain.AuthClientType;
import com.fitmix.user.application.UserAccountStore;
import com.fitmix.user.domain.UserAccount;
import com.fitmix.user.domain.UserStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);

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
        log.info("Login succeeded for user {} ({})", user.id(), clientType);
        return issue(user, refreshTokenService.create(user.id(), clientType, deviceName));
    }

    public AuthenticationResult refresh(String refreshToken) {
        IssuedRefreshToken rotated = refreshTokenService.rotate(refreshToken);
        UserAccount user = userAccountStore.findById(rotated.userId())
                .filter(account -> account.status() == UserStatus.ACTIVE)
                .orElseThrow(InvalidRefreshTokenException::new);
        log.debug("Access token refreshed for user {} ({})", user.id(), rotated.clientType());
        return issue(user, rotated);
    }

    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
        log.info("Logout completed");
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
