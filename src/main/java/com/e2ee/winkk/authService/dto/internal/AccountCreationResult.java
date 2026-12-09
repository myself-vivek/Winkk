package com.e2ee.winkk.authService.dto.internal;

import com.e2ee.winkk.authService.dto.response.AccountCreationResponse;

public record AccountCreationResult(
        AccountCreationResponse response,
        String accessToken,
        String refreshToken
) {
}
