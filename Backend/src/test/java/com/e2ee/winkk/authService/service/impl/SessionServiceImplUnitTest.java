package com.e2ee.winkk.authService.service.impl;

import com.e2ee.winkk.authService.dto.request.SessionInfoRequest;
import com.e2ee.winkk.authService.entity.Session;
import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.authService.repository.SessionRepository;
import com.e2ee.winkk.common.utils.JwtUtil;
import com.e2ee.winkk.deviceService.entity.Device;
import com.e2ee.winkk.deviceService.repository.DeviceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua_parser.Client;
import ua_parser.OS;
import ua_parser.Parser;
import ua_parser.UserAgent;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class SessionServiceImplUnitTest {

    @Mock
    private SessionRepository sessionRepository;

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private Parser parser;

    @Mock
    private JwtUtil  jwtUtil;

    @InjectMocks
    private SessionServiceImpl sessionService;

    @Test
    void createSession_shouldCreateAndSaveSessionSuccessfully() {

        UUID sessionId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Users user = mock(Users.class);

        Device device = mock(Device.class);

        when(user.getId()).thenReturn(userId);

        when(deviceRepository.getReferenceById(deviceId))
                .thenReturn(device);

        when(jwtUtil.getRefreshTokenExpirationSeconds())
                .thenReturn(180L);

        SessionInfoRequest info = new SessionInfoRequest(
                "tab-123",
                "Chrome",
                "120",
                "Windows",
                "11"
        );

        String hashedRefreshToken = "hashed-refresh-token";

        UUID result = sessionService.createSession(
                sessionId,
                user,
                deviceId,
                hashedRefreshToken,
                info,
                null
        );

        assertEquals(sessionId, result);

        ArgumentCaptor<Session> captor = ArgumentCaptor.forClass(Session.class);

        verify(sessionRepository).save(captor.capture());

        Session savedSession = captor.getValue();

        assertEquals(sessionId, savedSession.getId());
        assertSame(user, savedSession.getUser());
        assertSame(device, savedSession.getDevice());

        assertEquals(hashedRefreshToken, savedSession.getHashedRefreshToken());

        assertEquals("Chrome", savedSession.getBrowserName());
        assertEquals("120", savedSession.getBrowserVersion());
        assertEquals("Windows", savedSession.getOsName());
        assertEquals("11", savedSession.getOsVersion());

        assertEquals("tab-123", savedSession.getActiveTabId());

        assertTrue(savedSession.isActive());
        assertNotNull(savedSession.getLastActiveTime());
        assertNotNull(savedSession.getExpiryTime());

        assertEquals(
                savedSession.getLastActiveTime().plusSeconds(180),
                savedSession.getExpiryTime()
        );

        verify(jwtUtil).getRefreshTokenExpirationSeconds();
        verify(deviceRepository).getReferenceById(deviceId);
        verify(jwtUtil).getRefreshTokenExpirationSeconds();
        verify(parser, never()).parse(anyString());
    }

    @Test
    void createSession_shouldUseClientInfo_whenUserAgentIsNull(){
        UUID sessionId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        when(user.getId()).thenReturn(userId);

        when(deviceRepository.getReferenceById(deviceId)).thenReturn(device);

        when(jwtUtil.getRefreshTokenExpirationSeconds()).thenReturn(180L);

        SessionInfoRequest info = new SessionInfoRequest(
                "tab-123",
                "Client Browser",
                "99",
                "Client OS",
                "10"
        );

        UUID result = sessionService.createSession(
                sessionId,
                user,
                deviceId,
                "hashed-refresh-token",
                info,
                null
        );

        assertEquals(sessionId, result);

        ArgumentCaptor<Session> captor =
                ArgumentCaptor.forClass(Session.class);

        verify(sessionRepository).save(captor.capture());

        Session savedSession = captor.getValue();

        assertEquals("Client Browser", savedSession.getBrowserName());
        assertEquals("99", savedSession.getBrowserVersion());
        assertEquals("Client OS", savedSession.getOsName());
        assertEquals("10", savedSession.getOsVersion());
        assertEquals("tab-123", savedSession.getActiveTabId());

        verify(parser, never()).parse(anyString());
        verify(deviceRepository).getReferenceById(deviceId);
    }

    @Test
    void createSession_shouldUseClientInfo_whenUserAgentIsBlank(){
        UUID sessionId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        when(user.getId()).thenReturn(userId);

        when(deviceRepository.getReferenceById(deviceId)).thenReturn(device);

        when(jwtUtil.getRefreshTokenExpirationSeconds()).thenReturn(180L);

        SessionInfoRequest info = new SessionInfoRequest(
                "tab-123",
                "Client Browser",
                "99",
                "Client OS",
                "10"
        );

        UUID result = sessionService.createSession(
                sessionId,
                user,
                deviceId,
                "hashed-refresh-token",
                info,
                "   "
        );

        assertEquals(sessionId, result);

        ArgumentCaptor<Session> captor =
                ArgumentCaptor.forClass(Session.class);

        verify(sessionRepository).save(captor.capture());

        Session savedSession = captor.getValue();

        assertEquals("Client Browser", savedSession.getBrowserName());
        assertEquals("99", savedSession.getBrowserVersion());
        assertEquals("Client OS", savedSession.getOsName());
        assertEquals("10", savedSession.getOsVersion());

        verify(parser, never()).parse(anyString());
        verify(deviceRepository).getReferenceById(deviceId);
    }

    @Test
    void createSession_shouldPreferParsedInfo_whenUserAgentIsRecognized(){
        UUID sessionId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        when(user.getId()).thenReturn(userId);

        when(deviceRepository.getReferenceById(deviceId)).thenReturn(device);

        when(jwtUtil.getRefreshTokenExpirationSeconds()).thenReturn(180L);

        String userAgent =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

        Parser realParser = new Parser();

        Client parsedClient = realParser.parse(userAgent);

        when(parser.parse(anyString())).thenReturn(parsedClient);

        SessionInfoRequest info = new SessionInfoRequest(
                "tab-123",
                "Client Browser",
                "99",
                "Client OS",
                "10"
        );

        UUID result = sessionService.createSession(
                sessionId,
                user,
                deviceId,
                "hashed-refresh-token",
                info,
                userAgent
        );

        assertEquals(sessionId, result);

        ArgumentCaptor<Session> captor =
                ArgumentCaptor.forClass(Session.class);

        verify(sessionRepository).save(captor.capture());

        Session savedSession = captor.getValue();

        assertEquals(parsedClient.userAgent.family, savedSession.getBrowserName());
        assertEquals(parsedClient.userAgent.major, savedSession.getBrowserVersion());

        assertEquals(parsedClient.os.family, savedSession.getOsName());
        assertEquals(parsedClient.os.major, savedSession.getOsVersion());

        verify(parser).parse(userAgent);
        verify(deviceRepository).getReferenceById(deviceId);
    }

    @Test
    void createSession_shouldUseClientInfo_whenParserReturnsOther(){
        UUID sessionId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        when(user.getId()).thenReturn(userId);

        when(deviceRepository.getReferenceById(deviceId)).thenReturn(device);

        when(jwtUtil.getRefreshTokenExpirationSeconds()).thenReturn(180L);

        String userAgent = "CompletelyUnknownBrowser/1.0";

        Parser realParser = new Parser();
        Client parsedClient = realParser.parse(userAgent);

        when(parser.parse(userAgent)).thenReturn(parsedClient);

        assertEquals("Other", parsedClient.userAgent.family);
        assertEquals("Other", parsedClient.os.family);

        SessionInfoRequest info = new SessionInfoRequest(
                "tab-123",
                "Client Browser",
                "99",
                "Client OS",
                "10"
        );

        UUID result = sessionService.createSession(
                sessionId,
                user,
                deviceId,
                "hashed-refresh-token",
                info,
                userAgent
        );

        assertEquals(sessionId, result);

        ArgumentCaptor<Session> captor =
                ArgumentCaptor.forClass(Session.class);

        verify(sessionRepository).save(captor.capture());
        Session savedSession = captor.getValue();

        assertEquals("Client Browser", savedSession.getBrowserName());
        assertEquals("99", savedSession.getBrowserVersion());
        assertEquals("Client OS", savedSession.getOsName());
        assertEquals("10", savedSession.getOsVersion());

        verify(parser).parse(userAgent);
        verify(deviceRepository).getReferenceById(deviceId);
    }

    @Test
    void createSession_shouldUseUnknown_whenBrowserAndOsInfoAreUnavailable(){
        UUID sessionId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        when(user.getId()).thenReturn(userId);

        when(deviceRepository.getReferenceById(deviceId)).thenReturn(device);

        when(jwtUtil.getRefreshTokenExpirationSeconds()).thenReturn(180L);

        String userAgent = "CompletelyUnknownBrowser/1.0";

        Parser realParser = new Parser();

        Client parsedClient = realParser.parse(userAgent);

        when(parser.parse(userAgent)).thenReturn(parsedClient);

        SessionInfoRequest info = new SessionInfoRequest(
                "tab-123",
                null,
                null,
                null,
                null
        );

        UUID result = sessionService.createSession(
                sessionId,
                user,
                deviceId,
                "hashed-refresh-token",
                info,
                userAgent
        );

        assertEquals(sessionId, result);

        ArgumentCaptor<Session> captor =
                ArgumentCaptor.forClass(Session.class);

        verify(sessionRepository).save(captor.capture());

        Session savedSession = captor.getValue();

        assertEquals("unknown", savedSession.getBrowserName());
        assertEquals("unknown", savedSession.getBrowserVersion());
        assertEquals("unknown", savedSession.getOsName());
        assertEquals("unknown", savedSession.getOsVersion());

        verify(parser).parse(userAgent);
        verify(deviceRepository).getReferenceById(deviceId);
    }

    @Test
    void createSession_shouldUseUnknown_whenSessionInfoRequestIsNull(){
        UUID sessionId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        when(user.getId()).thenReturn(userId);

        when(deviceRepository.getReferenceById(deviceId))
                .thenReturn(device);

        when(jwtUtil.getRefreshTokenExpirationSeconds())
                .thenReturn(180L);

        UUID result = sessionService.createSession(
                sessionId,
                user,
                deviceId,
                "hashed-refresh-token",
                null,
                null
        );

        assertEquals(sessionId, result);

        ArgumentCaptor<Session> captor =
                ArgumentCaptor.forClass(Session.class);

        verify(sessionRepository).save(captor.capture());

        Session savedSession = captor.getValue();

        assertEquals("unknown", savedSession.getBrowserName());
        assertEquals("unknown", savedSession.getBrowserVersion());
        assertEquals("unknown", savedSession.getOsName());
        assertEquals("unknown", savedSession.getOsVersion());

        assertNull(savedSession.getActiveTabId());

        verify(parser, never()).parse(anyString());
        verify(deviceRepository).getReferenceById(deviceId);
    }

    @Test
    void isSessionValid_shouldReturnFalse_whenSessionDoesNotExist(){
        UUID sessionId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        when(sessionRepository.findByIdAndUser_IdAndIsActiveTrueAndExpiryTimeAfter(
                eq(sessionId),
                eq(userId),
                any(LocalDateTime.class)
        )).thenReturn(Optional.empty());

        boolean result = sessionService.isSessionValid(
                sessionId,
                userId,
                deviceId
        );

        assertFalse(result);

        verify(sessionRepository).findByIdAndUser_IdAndIsActiveTrueAndExpiryTimeAfter(
                eq(sessionId),
                eq(userId),
                any(LocalDateTime.class)
        );
        verifyNoInteractions(deviceRepository, jwtUtil, parser);
    }

    @Test
    void isSessionValid_shouldReturnFalse_whenDeviceIdDoesNotMatch(){
        UUID sessionId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        UUID registeredDeviceId = UUID.randomUUID();
        UUID requestedDeviceId = UUID.randomUUID();

        Session session = mock(Session.class);
        Device device = mock(Device.class);

        when(session.getDevice()).thenReturn(device);
        when(device.getId()).thenReturn(registeredDeviceId);

        when(sessionRepository.findByIdAndUser_IdAndIsActiveTrueAndExpiryTimeAfter(
                eq(sessionId),
                eq(userId),
                any(LocalDateTime.class)
        )).thenReturn(Optional.of(session));

        boolean result = sessionService.isSessionValid(
                sessionId,
                userId,
                requestedDeviceId
        );

        assertFalse(result);

        verify(session).getDevice();

        verify(device).getId();

        verify(session, never()).getRevokedTime();
        verify(device, never()).isRevoked();
    }

    @Test
    void isSessionValid_shouldReturnFalse_whenSessionIsRevoked(){
        UUID sessionId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Session session = mock(Session.class);
        Device device = mock(Device.class);

        when(sessionRepository
                .findByIdAndUser_IdAndIsActiveTrueAndExpiryTimeAfter(
                        eq(sessionId),
                        eq(userId),
                        any(LocalDateTime.class)
                ))
                .thenReturn(Optional.of(session));

        when(session.getDevice()).thenReturn(device);
        when(device.getId()).thenReturn(deviceId);

        when(session.getRevokedTime())
                .thenReturn(LocalDateTime.now());

        boolean result = sessionService.isSessionValid(
                sessionId,
                userId,
                deviceId
        );

        assertFalse(result);

        verify(session).getDevice();
        verify(device).getId();
        verify(session).getRevokedTime();

        verify(device, never()).isRevoked();
    }

    @Test
    void isSessionValid_shouldReturnFalse_whenDeviceIsRevoked(){
        UUID sessionId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Session session = mock(Session.class);
        Device device = mock(Device.class);

        when(sessionRepository
                .findByIdAndUser_IdAndIsActiveTrueAndExpiryTimeAfter(
                        eq(sessionId),
                        eq(userId),
                        any(LocalDateTime.class)
                ))
                .thenReturn(Optional.of(session));

        when(session.getDevice()).thenReturn(device);
        when(device.getId()).thenReturn(deviceId);

        when(session.getRevokedTime()).thenReturn(null);
        when(device.isRevoked()).thenReturn(true);

        boolean result = sessionService.isSessionValid(
                sessionId,
                userId,
                deviceId
        );

        assertFalse(result);

        verify(session, times(2)).getDevice();
        verify(device).getId();
        verify(session).getRevokedTime();
        verify(device).isRevoked();
    }

    @Test
    void createSession_shouldUseUnknown_whenClientInfoIsBlank(){
        UUID sessionId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        when(user.getId()).thenReturn(userId);

        when(deviceRepository.getReferenceById(deviceId))
                .thenReturn(device);

        when(jwtUtil.getRefreshTokenExpirationSeconds())
                .thenReturn(180L);

        String userAgent = "CompletelyUnknownBrowser/1.0";

        Parser realParser = new Parser();
        Client parsedClient = realParser.parse(userAgent);

        when(parser.parse(userAgent)).thenReturn(parsedClient);

        SessionInfoRequest info = new SessionInfoRequest(
                "tab-123",
                "   ",
                "   ",
                "   ",
                "   "
        );

        UUID result = sessionService.createSession(
                sessionId,
                user,
                deviceId,
                "hashed-refresh-token",
                info,
                userAgent
        );

        assertEquals(sessionId, result);

        ArgumentCaptor<Session> captor =
                ArgumentCaptor.forClass(Session.class);

        verify(sessionRepository).save(captor.capture());

        Session savedSession = captor.getValue();

        assertEquals("unknown", savedSession.getBrowserName());
        assertEquals("unknown", savedSession.getBrowserVersion());
        assertEquals("unknown", savedSession.getOsName());
        assertEquals("unknown", savedSession.getOsVersion());
    }

    @Test
    void createSession_shouldUseClientInfo_whenParsedValuesAreBlank(){
        UUID sessionId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        when(user.getId()).thenReturn(userId);

        when(deviceRepository.getReferenceById(deviceId))
                .thenReturn(device);

        when(deviceRepository.getReferenceById(deviceId))
                .thenReturn(device);

        when(jwtUtil.getRefreshTokenExpirationSeconds())
                .thenReturn(180L);

        String userAgent = "test-user-agent";

        Client parsedClient = new Client(
                new UserAgent("", "", null, null),
                new OS("", "", null, null, null),
                new ua_parser.Device("Other")
        );

        when(parser.parse(userAgent)).thenReturn(parsedClient);

        SessionInfoRequest info = new SessionInfoRequest(
                "tab-123",
                "Client Browser",
                "99",
                "Client OS",
                "10"
        );

        UUID result = sessionService.createSession(
                sessionId,
                user,
                deviceId,
                "hashed-refresh-token",
                info,
                userAgent
        );

        assertEquals(sessionId, result);

        ArgumentCaptor<Session> captor =
                ArgumentCaptor.forClass(Session.class);

        verify(sessionRepository).save(captor.capture());

        Session savedSession = captor.getValue();

        assertEquals("Client Browser", savedSession.getBrowserName());
        assertEquals("99", savedSession.getBrowserVersion());
        assertEquals("Client OS", savedSession.getOsName());
        assertEquals("10", savedSession.getOsVersion());

        // Verify
        verify(parser).parse(userAgent);
        verify(deviceRepository).getReferenceById(deviceId);
    }

    @Test
    void isSessionValid_shouldReturnTrue_whenSessionAndDeviceAreValid(){
        UUID sessionId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Session session = mock(Session.class);
        Device device = mock(Device.class);

        when(sessionRepository
                .findByIdAndUser_IdAndIsActiveTrueAndExpiryTimeAfter(
                        eq(sessionId),
                        eq(userId),
                        any(LocalDateTime.class)
                ))
                .thenReturn(Optional.of(session));

        when(session.getDevice()).thenReturn(device);
        when(device.getId()).thenReturn(deviceId);

        when(session.getRevokedTime()).thenReturn(null);
        when(device.isRevoked()).thenReturn(false);

        boolean result = sessionService.isSessionValid(
                sessionId,
                userId,
                deviceId
        );

        assertTrue(result);

        verify(sessionRepository).findByIdAndUser_IdAndIsActiveTrueAndExpiryTimeAfter(
                eq(sessionId),
                eq(userId),
                any(LocalDateTime.class)
        );

        verify(session, times(2)).getDevice();
        verify(device).getId();
        verify(session).getRevokedTime();
        verify(device).isRevoked();
    }
}