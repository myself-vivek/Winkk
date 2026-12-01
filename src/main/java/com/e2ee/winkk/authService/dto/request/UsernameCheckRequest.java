package com.e2ee.winkk.authService.dto.request;

import jakarta.validation.constraints.NotBlank;

public record UsernameCheckRequest(
        @NotBlank(message = "UserName can't be empty")
        String Username
) {
}
