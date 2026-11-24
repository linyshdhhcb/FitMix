package com.fitmix.auth.api;

import com.fitmix.auth.application.EmailLoginService;
import jakarta.validation.Valid;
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

    public EmailLoginController(EmailLoginService emailLoginService) {
        this.emailLoginService = emailLoginService;
    }

    @PostMapping("/code")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public EmailCodeAcceptedResponse requestCode(@Valid @RequestBody EmailCodeRequest request) {
        Duration ttl = emailLoginService.requestCode(request.email());
        return new EmailCodeAcceptedResponse(true, ttl.toSeconds());
    }
}
