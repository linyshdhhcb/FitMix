package com.fitmix.auth.api;

import com.fitmix.auth.application.AuthenticationResult;
import com.fitmix.auth.application.AuthenticationService;
import com.fitmix.auth.application.InvalidRefreshTokenException;
import com.fitmix.auth.domain.AuthClientType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthSessionController {
    private final AuthenticationService authenticationService;
    private final RefreshTokenCookieFactory cookieFactory;

    public AuthSessionController(
            AuthenticationService authenticationService,
            RefreshTokenCookieFactory cookieFactory
    ) {
        this.authenticationService = authenticationService;
        this.cookieFactory = cookieFactory;
    }

    @PostMapping("/token/refresh")
    public ResponseEntity<AuthTokenResponse> refresh(
            @RequestBody(required = false) RefreshTokenRequest request,
            HttpServletRequest servletRequest
    ) {
        String token = resolveToken(request, servletRequest);
        AuthenticationResult result = authenticationService.refresh(token);
        ResponseEntity.BodyBuilder response = ResponseEntity.ok();
        if (result.clientType() == AuthClientType.WEB) {
            response.header("Set-Cookie", cookieFactory.create(result.refreshToken(), result.refreshTokenExpiresAt()));
        }
        return response.body(AuthResponseMapper.toResponse(result));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestBody(required = false) RefreshTokenRequest request,
            HttpServletRequest servletRequest
    ) {
        authenticationService.logout(resolveToken(request, servletRequest));
        return ResponseEntity.noContent()
                .header("Set-Cookie", cookieFactory.clear())
                .build();
    }

    private String resolveToken(RefreshTokenRequest request, HttpServletRequest servletRequest) {
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            return request.refreshToken();
        }
        if (servletRequest.getCookies() != null) {
            for (Cookie cookie : servletRequest.getCookies()) {
                if (cookieFactory.name().equals(cookie.getName()) && !cookie.getValue().isBlank()) {
                    return cookie.getValue();
                }
            }
        }
        throw new InvalidRefreshTokenException();
    }
}
