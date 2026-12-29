package com.e2ee.winkk.authService.service.impl;

import com.e2ee.winkk.authService.dto.internal.AccountCreationResult;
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
import com.e2ee.winkk.common.utils.JwtUtil;
import com.e2ee.winkk.common.utils.TokenHasher;
import com.e2ee.winkk.deviceService.service.DeviceService;
import com.e2ee.winkk.deviceService.service.DeviceSignupSignatureVerifier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final SessionService sessionService;
    private final TokenHasher tokenHasher;
    private final DeviceSignupSignatureVerifier verifier;

    @Override
    @Transactional(readOnly = true)
    public UserNameResponse getUsernameCheckRequest(UsernameCheckRequest request) {
        String username = normalizeUsername(request.Username());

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
    public AccountCreationResult createAccount(AccountCreationRequest accountCreationRequest,
                                                 String userAgent) {


        verifier.verify(
                accountCreationRequest.reservationId(),
                accountCreationRequest.deviceRequest().identityPublicKey(),
                accountCreationRequest.deviceRequest().signupSignature()
        );


        String email = accountCreationRequest.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }

        String userName = store.getUsernameFromReservation(accountCreationRequest.reservationId());

        if(userName == null || userRepository.existsByUsername(userName)) {
            log.error("Username {} already exists or reservationId expired. ReservationId: {}",
                    userName, accountCreationRequest.reservationId());

            throw new ResourceNotFoundException("Username", accountCreationRequest.reservationId());
        }

        Users user = Users.builder()
                .username(userName)
                .email(email)
                .hashedPassword(passwordEncoder.encode(accountCreationRequest.password()))
                .onboardingStatus(OnboardingStatus.IN_PROGRESS)
                .onboardingStep(OnboardingStep.PROFILE_SETUP)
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
                tokenHasher.sha256Hex(refreshToken),
                accountCreationRequest.sessionInfoRequest(),
                userAgent
        );

        store.deleteReservationKey(accountCreationRequest.reservationId());

        log.debug("Account created successfully ReservationId = {}", accountCreationRequest.reservationId());

        return new AccountCreationResult(
                new AccountCreationResponse(
                        user.getId().toString(),
                        deviceId.toString(),
                        OnboardingStep.PROFILE_SETUP,
                        false
                ),
                accessToken,
                refreshToken
        );
    }

    private String normalizeUsername(String username) {

        String normalized = username.trim().toLowerCase(Locale.ROOT);

        if (normalized.startsWith("@")) {
            normalized = normalized.substring(1);
        }

        if (normalized.isBlank() || normalized.contains("@")) {
            throw new IllegalArgumentException("Invalid username");
        }

        return "@" + normalized;
    }
}
