package com.fitmix.auth.api;

import com.fitmix.auth.application.EmailLoginService;
import com.fitmix.auth.application.AuthenticationResult;
import com.fitmix.auth.application.AuthenticationService;
import com.fitmix.auth.domain.AuthClientType;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth/email")
public class EmailLoginController {
    private final EmailLoginService emailLoginService;
    private final AuthenticationService authenticationService;
    private final RefreshTokenCookieFactory cookieFactory;

    public EmailLoginController(
            EmailLoginService emailLoginService,
            AuthenticationService authenticationService,
            RefreshTokenCookieFactory cookieFactory
    ) {
        this.emailLoginService = emailLoginService;
        this.authenticationService = authenticationService;
        this.cookieFactory = cookieFactory;
    }

    @PostMapping("/code")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public EmailCodeAcceptedResponse requestCode(@Valid @RequestBody EmailCodeRequest request) {
        Duration ttl = emailLoginService.requestCode(request.email());
        return new EmailCodeAcceptedResponse(true, ttl.toSeconds());
    }

    @PostMapping("/verify")
    public ResponseEntity<AuthTokenResponse> verify(@Valid @RequestBody EmailVerifyRequest request) {
        AuthenticationResult result = authenticationService.login(
                request.email(), request.code(), request.clientType(), request.deviceName()
        );
        ResponseEntity.BodyBuilder response = ResponseEntity.ok();
        if (result.clientType() == AuthClientType.WEB) {
            response.header("Set-Cookie", cookieFactory.create(result.refreshToken(), result.refreshTokenExpiresAt()));
        }
        return response.body(AuthResponseMapper.toResponse(result));
    }
}
