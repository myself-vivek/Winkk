package com.e2ee.winkk.userService.profileService.dto;

import com.e2ee.winkk.common.enums.OnboardingStatus;
import com.e2ee.winkk.common.enums.OnboardingStep;

public record ProfileSetupResponse(
        OnboardingStep nextStep
) {
}
