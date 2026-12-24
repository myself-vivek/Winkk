package com.e2ee.winkk.authService.service.impl;

import com.e2ee.winkk.authService.dto.internal.RefreshTokenResult;
import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.authService.repository.UserRepository;
import com.e2ee.winkk.authService.service.AuthService;
import com.e2ee.winkk.authService.service.SessionService;
import com.e2ee.winkk.common.utils.JwtUtil;
import com.e2ee.winkk.common.utils.TokenHasher;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String INVALID_REFRESH_TOKEN =
            "Invalid refresh token";

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final SessionService sessionService;
    private final TokenHasher tokenHasher;

    @Override
    public RefreshTokenResult refreshToken(String refreshToken) {

        if (
                refreshToken == null ||
                        refreshToken.isBlank() ||
                        !jwtUtil.isRefreshToken(refreshToken)) {
            throw new BadCredentialsException(INVALID_REFRESH_TOKEN);
        }

        UUID userId = jwtUtil.getUserId(refreshToken);
        UUID deviceId = jwtUtil.getDeviceId(refreshToken);
        UUID sessionId = jwtUtil.getSessionId(refreshToken);

        Users user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException(INVALID_REFRESH_TOKEN));

        String newAccessToken = jwtUtil.generateAccessToken(
                user,
                deviceId,
                sessionId
        );

        String newRefreshToken = jwtUtil.generateRefreshToken(
                user,
                deviceId,
                sessionId
        );

        String currentRefreshTokenHash = tokenHasher.sha256Hex(refreshToken);

        String newRefreshTokenHash = tokenHasher.sha256Hex(newRefreshToken);

        boolean rotated = sessionService.rotateRefreshToken(
                sessionId,
                userId,
                deviceId,
                currentRefreshTokenHash,
                newRefreshTokenHash
        );

        if (!rotated) {
            throw new BadCredentialsException(INVALID_REFRESH_TOKEN);
        }

        return new RefreshTokenResult(
                newAccessToken,
                newRefreshToken
        );
    }
}
