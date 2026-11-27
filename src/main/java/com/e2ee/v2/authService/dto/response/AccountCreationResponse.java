package com.e2ee.v2.authService.dto.response;

import com.e2ee.v2.common.enums.OnboardingStep;

public record AccountCreationResponse(
        String userId,
        OnboardingStep nextStep,
        boolean onboardingCompleted
) {
}
