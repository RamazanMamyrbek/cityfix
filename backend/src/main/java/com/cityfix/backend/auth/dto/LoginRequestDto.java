package com.cityfix.backend.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequestDto(
        @Schema(example = "amina@cityfix.local")
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String email,

        @Schema(example = "StrongPass123!")
        @NotBlank(message = "Password is required")
        String password
) {

    public LoginRequestDto {
        email = email != null ? email.trim() : null;
    }
}
