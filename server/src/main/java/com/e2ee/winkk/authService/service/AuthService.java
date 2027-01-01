package com.e2ee.winkk.authService.service;

import com.e2ee.winkk.authService.dto.internal.RefreshTokenResult;

public interface AuthService {
    RefreshTokenResult refreshToken(String refreshToken);

    void logout(String refreshToken);
}
