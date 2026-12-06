package com.e2ee.winkk.authService.service.impl;

import com.e2ee.winkk.authService.dto.request.SessionInfoRequest;
import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.authService.service.SessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SessionServiceImpl implements SessionService {

    @Override
    public UUID createSession(UUID sessionId, Users user, UUID deviceId, String hashedRefreshToken, SessionInfoRequest sessionInfoRequest, String userAgent) {
        return null;
    }
}
