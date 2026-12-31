package com.e2ee.winkk.authService.service;

import com.e2ee.winkk.authService.dto.request.SessionInfoRequest;
import com.e2ee.winkk.authService.entity.Users;

import java.util.UUID;

public interface SessionService {
    public UUID createSession(UUID sessionId,
                              Users user,
                              UUID deviceId,
                              String hashedRefreshToken,
                              SessionInfoRequest sessionInfoRequest,
                              String userAgent);

    boolean isSessionValid(UUID sessionId, UUID userId, UUID deviceId);

    boolean rotateRefreshToken(UUID sessionId,
                               UUID userId,
                               UUID deviceId,
                               String currentRefreshTokenHash,
                               String newRefreshToken);

    boolean revokeSession(UUID sessionId, UUID userId, UUID deviceId, String refreshTokenHash);
}
