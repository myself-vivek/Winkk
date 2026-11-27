package com.e2ee.v2.authService.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AccountCreationRequest(
        @NotNull
        String reservationId,
        @Email(message = "Not a valid Email")
        String email,
        @NotBlank
        String password
) {
}
