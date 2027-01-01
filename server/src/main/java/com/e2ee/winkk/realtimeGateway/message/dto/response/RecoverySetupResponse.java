package com.e2ee.winkk.realtimeGateway.message.dto.response;

import com.e2ee.winkk.common.enums.OnboardingStep;

public record RecoverySetupResponse(
        OnboardingStep nextStep
) {
}
