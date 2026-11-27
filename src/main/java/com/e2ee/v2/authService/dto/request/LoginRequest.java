package com.e2ee.v2.authService.dto.request;

public record LoginRequest(
        String email,
        String password
) {
}
