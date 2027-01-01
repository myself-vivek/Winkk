package com.e2ee.winkk.keyService.service;

import com.e2ee.winkk.realtimeGateway.message.dto.request.RecoverySetupRequest;

import java.util.UUID;

public interface RecoverySetupService {

    void completeRecoverySetup(
            UUID userId,
            UUID deviceId,
            RecoverySetupRequest request
    );
}
