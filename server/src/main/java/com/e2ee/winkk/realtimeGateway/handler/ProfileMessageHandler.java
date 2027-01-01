package com.e2ee.winkk.realtimeGateway.handler;

import com.e2ee.winkk.common.enums.OnboardingStep;
import com.e2ee.winkk.realtimeGateway.message.MessageType;
import com.e2ee.winkk.realtimeGateway.message.dto.request.ProfileSetupRequest;
import com.e2ee.winkk.realtimeGateway.message.dto.request.WebSocketRequest;
import com.e2ee.winkk.realtimeGateway.message.dto.response.WebSocketResponse;
import com.e2ee.winkk.userService.profileService.dto.ProfileSetupResponse;
import com.e2ee.winkk.userService.profileService.service.ProfileService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ProfileMessageHandler implements MessageHandler{

    private final ProfileService profileService;

    private final ObjectMapper objectMapper;

    private final Validator validator;

    @Override
    public MessageType getMessageType() {
        return MessageType.PROFILE_SETUP;
    }

    @Override
    public MessageType getFailureType() {
        return MessageType.PROFILE_SETUP_FAILED;
    }


    @Override
    public WebSocketResponse handle(WebSocketSession session, WebSocketRequest request) {

        UUID userId = (UUID) session.getAttributes().get("userId");

        if (userId == null) {
            throw new IllegalStateException("Authenticated user not found");
        }

        ProfileSetupRequest payload = objectMapper.convertValue(
                request.payload(),
                ProfileSetupRequest.class
        );

        Set<ConstraintViolation<ProfileSetupRequest>> violations = validator.validate(payload);

        if(!violations.isEmpty()) {
            String errorMessage = violations.stream().map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining(", "));

            throw new IllegalArgumentException(errorMessage);
        }

        OnboardingStep nextStep = profileService.setupProfile(
                userId,
                payload.firstName(),
                payload.lastName(),
                payload.bio(),
                payload.profilePictureKey()
        );

        return new WebSocketResponse(
          MessageType.PROFILE_SETUP_SUCCESS,
          request.requestId(),
          new ProfileSetupResponse(nextStep),
          null
        );
    }
}
