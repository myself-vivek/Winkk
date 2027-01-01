package com.e2ee.winkk.userService.profileService.service;

import com.e2ee.winkk.common.enums.OnboardingStep;
import com.e2ee.winkk.userService.profileService.dto.ProfileSetupResponse;

import java.util.UUID;

public interface ProfileService {

    OnboardingStep setupProfile(
            UUID userId,
            String firstName,
            String lastName,
            String bio,
            String profilePictureKey
    );
}
