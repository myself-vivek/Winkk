package com.e2ee.winkk.authService.dto.internal;

public record RefreshTokenResult(
        String accessToken,
        String refreshToken
) {
}
