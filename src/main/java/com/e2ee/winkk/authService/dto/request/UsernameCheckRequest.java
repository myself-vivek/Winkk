package com.e2ee.winkk.authService.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UsernameCheckRequest(
        @Pattern(
                regexp = "^[^@]+$",
                message = "Username cannot contain @"
        )
        @NotBlank(message = "UserName can't be empty")
        String Username
) {
}
