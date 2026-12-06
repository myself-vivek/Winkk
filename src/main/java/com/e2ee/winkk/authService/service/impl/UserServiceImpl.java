package com.e2ee.winkk.authService.service.impl;

import com.e2ee.winkk.authService.dto.request.AccountCreationRequest;
import com.e2ee.winkk.authService.dto.request.UsernameCheckRequest;
import com.e2ee.winkk.authService.dto.response.AccountCreationResponse;
import com.e2ee.winkk.authService.dto.response.UserNameResponse;
import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.authService.repository.UserRepository;
import com.e2ee.winkk.authService.service.SessionService;
import com.e2ee.winkk.authService.service.UserService;
import com.e2ee.winkk.authService.store.UsernameReservationStore;
import com.e2ee.winkk.common.dto.exception.EmailAlreadyExistsException;
import com.e2ee.winkk.common.dto.exception.ResourceNotFoundException;
import com.e2ee.winkk.common.enums.OnboardingStatus;
import com.e2ee.winkk.common.enums.OnboardingStep;
import com.e2ee.winkk.common.enums.Provider;
import com.e2ee.winkk.common.utils.CookieUtil;
import com.e2ee.winkk.common.utils.JwtUtil;
import com.e2ee.winkk.deviceService.service.DeviceService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UsernameReservationStore store;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final DeviceService  deviceService;
    private final CookieUtil cookieUtil;
    private final SessionService sessionService;

    @Override
    @Transactional(readOnly = true)
    public UserNameResponse getUsernameCheckRequest(UsernameCheckRequest request) {
        String username = request.Username().trim().toLowerCase(Locale.ROOT);

        if(store.isReserved(username)) {
            return new UserNameResponse(false, null);
        }

        if(userRepository.existsByUsername(username)){
            return new UserNameResponse(false, null);
        }

        String token = UUID.randomUUID().toString();

        boolean reserved = store.reserve(username, token);

        if(!reserved) {
            return new UserNameResponse(false, null);
        }

        return new UserNameResponse(true, token);
    }

    @Override
    @Transactional
    public AccountCreationResponse createAccount(AccountCreationRequest accountCreationRequest,
                                                 String userAgent,
                                                 HttpServletResponse response) {

        if (userRepository.existsByEmail(accountCreationRequest.email())) {
            throw new EmailAlreadyExistsException();
        }

        String userName = store.getUsernameFromReservation(accountCreationRequest.reservationId());

        if(userName == null || userRepository.existsByUsername(userName)) {
            log.error("Username {} already exists or reservationId expired {}",
                    accountCreationRequest.reservationId(), userName);

            throw new ResourceNotFoundException("Username", accountCreationRequest.reservationId());
        }

        Users user = Users.builder()
                .username(userName)
                .email(accountCreationRequest.email())
                .hashedPassword(passwordEncoder.encode(accountCreationRequest.password()))
                .onboardingStatus(OnboardingStatus.IN_PROGRESS)
                .onboardingStep(OnboardingStep.ACCOUNT_SETUP)
                .provider(Provider.LOCAL)
                .build();

        userRepository.save(user);

        UUID deviceId = deviceService.registerDevice(
                user,
                accountCreationRequest.deviceRequest(),
                accountCreationRequest.reservationId()
        );

        UUID sessionId = UUID.randomUUID();

        String accessToken = jwtUtil.generateAccessToken(user, deviceId, sessionId);
        String refreshToken = jwtUtil.generateRefreshToken(user, deviceId, sessionId);

        sessionService.createSession(
                sessionId,
                user,
                deviceId,
                sha256Hex(refreshToken),
                accountCreationRequest.sessionInfoRequest(),
                userAgent
        );

        cookieUtil.setAuthCookie(response,
                accessToken,
                refreshToken,
                jwtUtil.getAccessTokenExpirationSeconds(),
                jwtUtil.getRefreshTokenExpirationSeconds()
        );

        store.deleteReservationKey(accountCreationRequest.reservationId());

        log.debug("Account created successfully ReservationId = {}", accountCreationRequest.reservationId());

        return new AccountCreationResponse(
                user.getId().toString(),OnboardingStep.PROFILE_SETUP,false
        );
    }

    private static String sha256Hex(String token) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
