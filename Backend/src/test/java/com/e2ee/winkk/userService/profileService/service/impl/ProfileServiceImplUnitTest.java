package com.e2ee.winkk.userService.profileService.service.impl;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.authService.repository.UserRepository;
import com.e2ee.winkk.common.dto.exception.ResourceNotFoundException;
import com.e2ee.winkk.common.enums.OnboardingStatus;
import com.e2ee.winkk.common.enums.OnboardingStep;
import com.e2ee.winkk.common.storage.service.S3StorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfileServiceImplUnitTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private S3StorageService s3StorageService;

    @InjectMocks
    private ProfileServiceImpl profileService;

    @Test
    void setupProfile_shouldThrowResourceNotFoundException_whenUserDoesNotExist() {
        UUID  userId = UUID.randomUUID();

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // Ack and assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> profileService.setupProfile(userId, "test",
                        "test", "test",
                        null)
        );

        verify(userRepository).findById(userId);

        verify(userRepository, never()).save(any(Users.class));

        verifyNoInteractions(s3StorageService);

    }

    @Test
    void setupProfile_shouldThrowIllegalArgumentException_whenOnboardingStepIsInvalid(){

        UUID userId = UUID.randomUUID();

        Users user = mock(Users.class);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        when(user.getOnboardingStep()).thenReturn(OnboardingStep.ACCOUNT_SETUP);

        // Ack
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> profileService.setupProfile(userId, "test",
                        "test", "test",
                        null)
        );
        assertEquals("Invalid onboarding step",  exception.getMessage());

        verify(userRepository, never()).save(any(Users.class));
        verifyNoInteractions(s3StorageService);
    }

    @Test
    void setupProfile_shouldKeepDefaultPicture_whenProfilePictureKeyIsNull(){

        UUID userId = UUID.randomUUID();

        String defaultPictureKey =  "profile/default/copy-of-default-avatar.webp";

        Users user = Users.builder()
                .onboardingStep(OnboardingStep.PROFILE_SETUP)
                .profilePictureKey(defaultPictureKey)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        OnboardingStep nextStep = profileService.setupProfile(
                userId,
                "test",
                "test",
                "test",
                null
        );

        assertEquals(OnboardingStep.RECOVERY_SETUP, nextStep);
        assertEquals(defaultPictureKey, user.getProfilePictureKey());
        assertEquals(OnboardingStatus.IN_PROGRESS, user.getOnboardingStatus());

        verify(userRepository).save(user);
        verifyNoInteractions(s3StorageService);
    }

    @Test
    void setupProfile_shouldKeepDefaultPicture_whenProfilePictureKeyIsBlank(){

        UUID userId = UUID.randomUUID();
        String defaultPictureKey = "profile/default/copy-of-default-avatar.webp";

        Users user = Users.builder()
                .onboardingStep(OnboardingStep.PROFILE_SETUP)
                .profilePictureKey(defaultPictureKey)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        OnboardingStep nextStep = profileService.setupProfile(
                userId, "test", "test", "test", "    "
        );

        assertEquals(OnboardingStep.RECOVERY_SETUP, nextStep);
        assertEquals(defaultPictureKey, user.getProfilePictureKey());

        verify(userRepository).save(user);
        verifyNoInteractions(s3StorageService);
    }

    @Test
    void setupProfile_shouldAcceptDefaultPicture_whenPictureExistsInS3(){

        UUID userId = UUID.randomUUID();
        String defaultPictureKey = "profile/default/copy-of-default-avatar.webp";

        Users user = Users.builder()
                .onboardingStep(OnboardingStep.PROFILE_SETUP)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        when(s3StorageService.exists(defaultPictureKey)).thenReturn(true);

        OnboardingStep nextStep = profileService.setupProfile(
                userId, "test", "test", "test", defaultPictureKey
        );

        assertEquals(OnboardingStep.RECOVERY_SETUP, nextStep);
        assertEquals(defaultPictureKey, user.getProfilePictureKey());

        verify(s3StorageService).exists(defaultPictureKey);
        verify(userRepository).save(user);
    }

    @Test
    void setupProfile_shouldThrowException_whenDefaultPictureDoesNotExistInS3(){
        UUID userId = UUID.randomUUID();
        String defaultPictureKey = "profile/default/copy-of-default-avatar.webp";

        Users user = Users.builder()
                .onboardingStep(OnboardingStep.PROFILE_SETUP)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        when(s3StorageService.exists(defaultPictureKey)).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> profileService.setupProfile(
                        userId, "test", "test", "test", defaultPictureKey
                )
        );

        assertEquals("Default profile picture not found",  exception.getMessage());

        verify(s3StorageService).exists(defaultPictureKey);
        verify(userRepository, never()).save(any(Users.class));
    }

    @Test
    void setupProfile_shouldRejectPicture_whenPictureBelongsToAnotherUser(){

        UUID userId = UUID.randomUUID();
        UUID anotherUserId = UUID.randomUUID();

        String anotherUsersPictureKey = "profile/users/" + anotherUserId + "/image.jpg";

        Users user = Users.builder()
                .onboardingStep(OnboardingStep.PROFILE_SETUP)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> profileService.setupProfile(
                        userId, "test", "test", "test", anotherUsersPictureKey
                )
        );

        assertEquals("Invalid profile picture ownership", exception.getMessage());

        verify(userRepository).findById(userId);
        verify(userRepository, never()).save(any(Users.class));

        verifyNoInteractions(s3StorageService);
    }

    @Test
    void setupProfile_shouldThrowException_whenUserPictureDoesNotExistInS3(){

        UUID userId = UUID.randomUUID();

        String profilePictureKey = "profile/users/" + userId + "/image.jpg";

        Users user = Users.builder()
                .onboardingStep(OnboardingStep.PROFILE_SETUP)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        when(s3StorageService.exists(profilePictureKey)).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> profileService.setupProfile(
                        userId, "test", "test", "test", profilePictureKey
                )
        );

        assertEquals("Profile picture not found", exception.getMessage());

        verify(s3StorageService).exists(profilePictureKey);
        verify(userRepository, never()).save(any(Users.class));
    }

    @Test
    void setupProfile_shouldUpdateProfile_whenCustomPictureIsValid(){

        UUID userId = UUID.randomUUID();

        String profilePictureKey = "profile/users/" + userId + "/image.jpg";

        Users user = Users.builder()
                .onboardingStep(OnboardingStep.PROFILE_SETUP)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        when(s3StorageService.exists(profilePictureKey)).thenReturn(true);

        OnboardingStep nextStep = profileService.setupProfile(
                userId, "test", "test", "test", profilePictureKey
        );

        assertEquals("test",  user.getFirstName());
        assertEquals("test",  user.getLastName());
        assertEquals("test", user.getUserBio());

        assertEquals(profilePictureKey, user.getProfilePictureKey());

        assertEquals(OnboardingStatus.IN_PROGRESS, user.getOnboardingStatus());

        assertEquals(OnboardingStep.RECOVERY_SETUP, user.getOnboardingStep());

        assertEquals(OnboardingStep.RECOVERY_SETUP, nextStep);

        verify(s3StorageService).exists(profilePictureKey);

        verify(userRepository).save(user);

    }
}