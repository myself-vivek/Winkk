package com.e2ee.winkk.userService.profileService.service.impl;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.authService.repository.UserRepository;
import com.e2ee.winkk.common.dto.exception.ResourceNotFoundException;
import com.e2ee.winkk.common.enums.OnboardingStatus;
import com.e2ee.winkk.common.enums.OnboardingStep;
import com.e2ee.winkk.common.storage.service.S3StorageService;
import com.e2ee.winkk.userService.profileService.dto.ProfileSetupResponse;
import com.e2ee.winkk.userService.profileService.service.ProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private static final String DEFAULT_PROFILE_PICTURE_KEY =
            "profile/default/copy-of-default-avatar.webp";

    private final UserRepository userRepository;
    private final S3StorageService  s3StorageService;

    @Override
    @Transactional
    public OnboardingStep setupProfile(UUID userId, String firstName, String lastName, String bio, String profilePictureKey) {
        Users user =  userRepository.findById(userId).orElseThrow(
                ()-> new ResourceNotFoundException("Users", userId.toString()));

        if(user.getOnboardingStep() != OnboardingStep.PROFILE_SETUP){
            throw new IllegalArgumentException("Invalid onboarding step");
        }

        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUserBio(bio);

        if(profilePictureKey != null && !profilePictureKey.isBlank()){
            validateProfilePicture(userId, profilePictureKey);
            user.setProfilePictureKey(profilePictureKey);
        }

        user.setOnboardingStatus(OnboardingStatus.IN_PROGRESS);
        user.setOnboardingStep(OnboardingStep.RECOVERY_SETUP);
        userRepository.save(user);

        return user.getOnboardingStep();
    }

    private void validateProfilePicture(UUID userId, String profilePictureKey){
        if(profilePictureKey == null || profilePictureKey.isBlank()){
            return;
        }


        if (DEFAULT_PROFILE_PICTURE_KEY.equals(profilePictureKey)) {

            if (!s3StorageService.exists(profilePictureKey)) {
                throw new IllegalArgumentException("Default profile picture not found");
            }
            return;
        }

        String expectedPrefix = "profile/users/"+ userId +"/";

        if(!profilePictureKey.startsWith(expectedPrefix)){
            throw new IllegalArgumentException("Invalid profile picture ownership");
        }

        if(!s3StorageService.exists(profilePictureKey)){
            throw new IllegalArgumentException("Profile picture not found");
        }
    }
}
