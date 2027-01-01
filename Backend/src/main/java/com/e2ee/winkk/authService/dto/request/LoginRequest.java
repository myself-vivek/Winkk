package com.e2ee.winkk.authService.dto.request;

public record LoginRequest(
        String email,
        String password
) {
}
