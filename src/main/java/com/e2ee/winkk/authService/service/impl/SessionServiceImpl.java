package com.e2ee.winkk.authService.service.impl;

import com.e2ee.winkk.authService.dto.request.SessionInfoRequest;
import com.e2ee.winkk.authService.entity.Session;
import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.authService.repository.SessionRepository;
import com.e2ee.winkk.authService.service.SessionService;
import com.e2ee.winkk.common.utils.JwtUtil;
import com.e2ee.winkk.deviceService.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua_parser.Client;
import ua_parser.Parser;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SessionServiceImpl implements SessionService {

    private static final String UNKNOWN = "unknown";

    private final SessionRepository sessionRepository;
    private final Parser parser;
    private final DeviceRepository deviceRepository;
    private final JwtUtil jwtUtil;


    // Prefer what the server parsed from the User-Agent header; fall back to the client's value.
    // The parser returns "Other" when it can't identify something.
    private static String pick(String parsed, String fromClient){
        if(parsed != null && !parsed.isBlank() && !"Other".equals(parsed)){
            return parsed;
        }
        if(fromClient != null && !fromClient.isBlank()){
            return fromClient;
        }
        return UNKNOWN;
    }
    @Override
    @Transactional
    public UUID createSession(UUID sessionId,
                              Users user,
                              UUID deviceId,
                              String hashedRefreshToken,
                              SessionInfoRequest sessionInfoRequest,
                              String userAgent) {

        Client ua = (userAgent == null || userAgent.isBlank()) ?
                null : parser.parse(userAgent);

        String browserName = pick(ua == null ? null : ua.userAgent.family,
                sessionInfoRequest == null ? null : sessionInfoRequest.browserName());

        String browserVersion = pick(ua == null ? null : ua.userAgent.major,
                sessionInfoRequest == null ? null : sessionInfoRequest.browserVersion());

        String osName = pick(ua == null ? null : ua.os.family,
                sessionInfoRequest == null ? null : sessionInfoRequest.osName());

        String osVersion = pick(ua == null ? null : ua.os.major,
                sessionInfoRequest == null ? null : sessionInfoRequest.osVersion());

        LocalDateTime now = LocalDateTime.now();

        Session session = Session.builder()
                .id(sessionId)
                .user(user)
                .device(deviceRepository.getReferenceById(deviceId))
                .hashedRefreshToken(hashedRefreshToken)
                .browserName(browserName)
                .browserVersion(browserVersion)
                .osName(osName)
                .osVersion(osVersion)
                .activeTabId(
                        sessionInfoRequest == null ? null : sessionInfoRequest.activeTabId()
                )
                .lastActiveTime(now)
                .expiryTime(
                        now.plusSeconds(jwtUtil.getRefreshTokenExpirationSeconds())
                )
                .build();

        sessionRepository.save(session);

        log.debug("Session created sessionId = {} userId = {} deviceId = {}",
                sessionId, user.getId(), deviceId);

        return session.getId();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isSessionValid(UUID sessionId, UUID userId, UUID deviceId) {
        return sessionRepository.findByIdAndUser_IdAndIsActiveTrueAndExpiryTimeAfter(
                sessionId,
                userId,
                LocalDateTime.now()
        ).filter(session -> session.getDevice().getId().equals(deviceId))
                .filter(session -> session.getRevokedTime() == null)
                .filter(session -> !session.getDevice().isRevoked())
                .isPresent();
    }
}
