package com.e2ee.winkk.realtimeGateway.handler;

import com.e2ee.winkk.common.enums.OnboardingStep;
import com.e2ee.winkk.keyService.service.RecoverySetupService;
import com.e2ee.winkk.realtimeGateway.message.MessageType;
import com.e2ee.winkk.realtimeGateway.message.dto.request.RecoverySetupRequest;
import com.e2ee.winkk.realtimeGateway.message.dto.request.WebSocketRequest;
import com.e2ee.winkk.realtimeGateway.message.dto.response.RecoverySetupResponse;
import com.e2ee.winkk.realtimeGateway.message.dto.response.WebSocketResponse;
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
public class RecoverySetupMessageHandler implements MessageHandler{

    private final RecoverySetupService recoverySetupService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    @Override
    public MessageType getMessageType() {
        return MessageType.RECOVERY_SETUP;
    }

    @Override
    public MessageType getFailureType() {
        return MessageType.RECOVERY_SETUP_FAILED;
    }

    @Override
    public WebSocketResponse handle(WebSocketSession session, WebSocketRequest request) {

        UUID userId = (UUID) session.getAttributes().get("userId");
        UUID deviceId = (UUID) session.getAttributes().get("deviceId");

        if(userId == null || deviceId == null){
            throw new IllegalStateException(
                    "Authenticated user or device not found"
            );
        }

        RecoverySetupRequest payload = objectMapper.convertValue(
                request.payload(), RecoverySetupRequest.class
        );

        Set<ConstraintViolation<RecoverySetupRequest>> violations = validator.validate(payload);

        if(!violations.isEmpty()){
            String errorMessage = violations.stream().map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining(", "));

            throw new IllegalArgumentException(errorMessage);
        }

        recoverySetupService.completeRecoverySetup(userId,deviceId,payload);

        return new WebSocketResponse(
                MessageType.RECOVERY_SETUP_SUCCESS,
                request.requestId(),
                new RecoverySetupResponse(OnboardingStep.COMPLETED),
                null
        );
    }
}
