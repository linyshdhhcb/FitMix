package com.fitmix.auth.api;

import com.fitmix.auth.domain.AuthClientType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EmailVerifyRequest(
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @Pattern(regexp = "\\d{6}") String code,
        @NotNull AuthClientType clientType,
        @Size(max = 128) String deviceName
) {
}
