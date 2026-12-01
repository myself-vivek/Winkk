package com.e2ee.winkk.authService.dto.response;

import com.e2ee.winkk.common.enums.OnboardingStep;

public record AccountCreationResponse(
        String userId,
        OnboardingStep nextStep,
        boolean onboardingCompleted
) {
}
