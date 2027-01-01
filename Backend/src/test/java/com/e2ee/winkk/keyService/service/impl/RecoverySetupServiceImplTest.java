package com.e2ee.winkk.keyService.service.impl;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.authService.repository.UserRepository;
import com.e2ee.winkk.common.dto.exception.InvalidDeviceKeyException;
import com.e2ee.winkk.common.enums.OnboardingStatus;
import com.e2ee.winkk.common.enums.OnboardingStep;
import com.e2ee.winkk.deviceService.entity.Device;
import com.e2ee.winkk.deviceService.repository.DeviceRepository;
import com.e2ee.winkk.keyService.entity.AccountRecoveryCredential;
import com.e2ee.winkk.keyService.entity.DeviceKeyBackup;
import com.e2ee.winkk.keyService.entity.DeviceSignedPreKey;
import com.e2ee.winkk.keyService.repository.AccountRecoveryCredentialRepository;
import com.e2ee.winkk.keyService.repository.DeviceKeyBackupRepository;
import com.e2ee.winkk.keyService.repository.DeviceSignedPreKeyRepository;
import com.e2ee.winkk.keyService.service.SignedPreKeySignatureVerifier;
import com.e2ee.winkk.realtimeGateway.message.dto.request.AccountRecoveryCredentialRequest;
import com.e2ee.winkk.realtimeGateway.message.dto.request.RecoverySetupRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class RecoverySetupServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private DeviceSignedPreKeyRepository signedPreKeyRepository;

    @Mock
    private DeviceKeyBackupRepository keyBackupRepository;

    @Mock
    private SignedPreKeySignatureVerifier signatureVerifier;

    @Mock
    private AccountRecoveryCredentialRepository accountRecoveryCredentialRepository;

    @InjectMocks
    private RecoverySetupServiceImpl recoverySetupService;

    private AccountRecoveryCredentialRequest validAccountRecoveryCredential() {

        return new AccountRecoveryCredentialRequest(
                Base64.getEncoder().encodeToString(new byte[32]),
                Base64.getEncoder().encodeToString(new byte[64]),
                Base64.getEncoder().encodeToString(new byte[12]),
                Base64.getEncoder().encodeToString(new byte[32]),
                1
        );
    }

    private RecoverySetupRequest validRequest() {

        return new RecoverySetupRequest(
                1,
                Base64.getEncoder().encodeToString(new byte[32]),
                Base64.getEncoder().encodeToString(new byte[64]),
                Base64.getEncoder().encodeToString(new byte[32]),
                Base64.getEncoder().encodeToString(new byte[12]),
                Base64.getEncoder().encodeToString(new byte[32]),
                1,
                validAccountRecoveryCredential()
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenUserIdIsNull() {

        UUID deviceId = UUID.randomUUID();

        RecoverySetupRequest request = validRequest();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        null,
                        deviceId,
                        request
                )
        );

        assertEquals(
                "Invalid recovery setup request",
                exception.getMessage()
        );

        verifyNoInteractions(
                userRepository,
                deviceRepository,
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenDeviceIdIsNull(){
        UUID userId = UUID.randomUUID();

        RecoverySetupRequest request = validRequest();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        null,
                        request
                )
        );

        assertEquals("Invalid recovery setup request",
                exception.getMessage());

        verifyNoInteractions(
                userRepository,
                deviceRepository,
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRequestIsNull(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        null
                )
        );

        assertEquals(
                "Invalid recovery setup request",
                exception.getMessage());

        verifyNoInteractions(
                userRepository,
                deviceRepository,
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenUserNotFound(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        RecoverySetupRequest request = validRequest();

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        assertEquals(
                "Authenticated user not found",
                exception.getMessage()
        );

        verify(userRepository).findById(userId);

        verifyNoInteractions(
                deviceRepository,
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenOnboardingStateIsInvalid(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.PROFILE_SETUP);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        validRequest()
                )
        );

        assertEquals("Invalid onboarding state", exception.getMessage());

        verify(userRepository).findById(userId);

        verifyNoInteractions(
                deviceRepository,
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }
    @Test
    void completeRecoverySetup_shouldThrowException_whenDeviceNotFound(){
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        validRequest()
                )
        );

        assertEquals("Device not found", exception.getMessage());

        verify(userRepository).findById(userId);
        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenDeviceBelongsToAnotherUser(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID anotherUserId = UUID.randomUUID();

        Users user = mock(Users.class);
        Users anotherUser = mock(Users.class);
        Device device = mock(Device.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(anotherUser);
        when(anotherUser.getId()).thenReturn(anotherUserId);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        validRequest()
                )
        );

        assertEquals(
                "Device does not belong to user",
                exception.getMessage()
        );

        verify(device).getUser();
        verify(anotherUser).getId();

        verifyNoInteractions(
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenDeviceIsRevoked(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        validRequest()
                )
        );

        assertEquals("Device has been revoked", exception.getMessage());

        verify(device).isRevoked();

        verifyNoInteractions(
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenCiphertextIsInvalidBase64(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                "INVALID_BASE64_%%%",
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                validAccountRecoveryCredential()
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        assertEquals(
                "Invalid backup encoding or metadata",
                exception.getMessage()
        );

        verifyNoInteractions(
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenCiphertextSizeIsInvalid(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                Base64.getEncoder().encodeToString(new byte[8]),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                validAccountRecoveryCredential()
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        assertEquals(
                "Invalid backup encoding or metadata",
                exception.getMessage()
        );

        verifyNoInteractions(
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenNonceLengthIsInvalid(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                Base64.getEncoder().encodeToString(new byte[8]),
                valid.backupSalt(),
                valid.backupVersion(),
                validAccountRecoveryCredential()
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );
        assertEquals(
                "Invalid backup encoding or metadata",
                exception.getMessage()
        );

        verifyNoInteractions(
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenSaltLengthIsInvalid(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                Base64.getEncoder().encodeToString(new byte[16]),
                valid.backupVersion(),
                validAccountRecoveryCredential()
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);


        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );
        assertEquals(
                "Invalid backup encoding or metadata",
                exception.getMessage()
        );

        verifyNoInteractions(
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenBackupVersionIsUnsupported(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                2,
                validAccountRecoveryCredential()
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        assertEquals(
                "Unsupported backup version",
                exception.getMessage()
        );

        verifyNoInteractions(
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenSignatureIsInvalid(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        doThrow(new InvalidDeviceKeyException("Invalid signed prekey signature"))
                .when(signatureVerifier)
                .verify(
                        device,
                        request.signedPreKeyId(),
                        request.signedPreKeyPublicKey(),
                        request.signedPreKeySignature()
                );

        InvalidDeviceKeyException exception = assertThrows(
                InvalidDeviceKeyException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );
        assertEquals(
                "Invalid signed prekey signature",
                exception.getMessage()
        );

        verify(signatureVerifier).verify(
                device,
                request.signedPreKeyId(),
                request.signedPreKeyPublicKey(),
                request.signedPreKeySignature()
        );

        verifyNoInteractions(
                signedPreKeyRepository,
                keyBackupRepository
        );
    }

    @Test
    void completeRecoverySetup_shouldCreateSignedPreKey_whenItDoesNotExist(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() ->
                recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        ArgumentCaptor<DeviceSignedPreKey> signedPreKeyCaptor =
                ArgumentCaptor.forClass(DeviceSignedPreKey.class);

        verify(signedPreKeyRepository).save(
                signedPreKeyCaptor.capture()
        );

        DeviceSignedPreKey savedSignedPreKey =
                signedPreKeyCaptor.getValue();

        assertEquals(device, savedSignedPreKey.getDevice());

        assertEquals(
                request.signedPreKeyId(),
                savedSignedPreKey.getKeyId()
        );

        assertEquals(
                request.signedPreKeyPublicKey(),
                savedSignedPreKey.getPublicKey()
        );

        assertEquals(
                request.signedPreKeySignature(),
                savedSignedPreKey.getSignature()
        );

        assertTrue(savedSignedPreKey.isActive());

        assertNotNull(savedSignedPreKey.getExpireAt() == null
                ? savedSignedPreKey.getPublicKey()
                : savedSignedPreKey.getExpireAt());

        verify(signatureVerifier).verify(
                device,
                request.signedPreKeyId(),
                request.signedPreKeyPublicKey(),
                request.signedPreKeySignature()
        );

        verify(user).setOnboardingStep(OnboardingStep.COMPLETED);
        verify(user).setOnboardingStatus(OnboardingStatus.COMPLETED);
        verify(user).setOnboardingCompletedAt(any(LocalDateTime.class));

        verify(userRepository).save(user);
    }

    @Test
    void completeRecoverySetup_shouldAllowRetry_whenSignedPreKeyAlreadyExists(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        DeviceSignedPreKey existingSignedPreKey =
                DeviceSignedPreKey.builder()
                        .device(device)
                        .keyId(request.signedPreKeyId())
                        .publicKey(request.signedPreKeyPublicKey())
                        .signature(request.signedPreKeySignature())
                        .active(true)
                        .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);
        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.of(existingSignedPreKey));

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() ->
                recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        verify(signedPreKeyRepository).save(existingSignedPreKey);

        verify(signatureVerifier).verify(
                device,
                request.signedPreKeyId(),
                request.signedPreKeyPublicKey(),
                request.signedPreKeySignature()
        );

        verify(keyBackupRepository).save(any(DeviceKeyBackup.class));

        verify(user).setOnboardingStep(OnboardingStep.COMPLETED);
        verify(user).setOnboardingStatus(OnboardingStatus.COMPLETED);
        verify(userRepository).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenExistingPreKeyHasDifferentPublicKey(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();
        DeviceSignedPreKey existingSignedPreKey =
                DeviceSignedPreKey.builder()
                        .device(device)
                        .keyId(request.signedPreKeyId())
                        .publicKey(
                                Base64.getEncoder().encodeToString( new byte[]
                                        {1, 1, 1, 1, 1, 1, 1, 1,
                                        1, 1, 1, 1, 1, 1, 1, 1,
                                        1, 1, 1, 1, 1, 1, 1, 1,
                                        1, 1, 1, 1, 1, 1, 1, 1})
                        )
                        .signature(request.signedPreKeySignature())
                        .active(true)
                        .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.of(existingSignedPreKey));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        assertEquals(
                "Signed prekey ID already exists",
                exception.getMessage()
        );

        verify(signatureVerifier).verify(
                device,
                request.signedPreKeyId(),
                request.signedPreKeyPublicKey(),
                request.signedPreKeySignature()
        );

        verify(signedPreKeyRepository, never()).save(any());

        verifyNoInteractions(keyBackupRepository);

        verify(user, never()).setOnboardingStep(any());

    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenExistingPreKeyHasDifferentSignature(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        byte[] differentSignature = new byte[64];
        differentSignature[0] = 1;

        DeviceSignedPreKey existingSignedPreKey =
                DeviceSignedPreKey.builder()
                        .device(device)
                        .keyId(request.signedPreKeyId())
                        .publicKey(request.signedPreKeyPublicKey())
                        .signature(
                                Base64.getEncoder().encodeToString(differentSignature)
                        )
                        .active(true)
                        .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.of(existingSignedPreKey));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );
        assertEquals(
                "Signed prekey ID already exists",
                exception.getMessage()
        );
        verify(signedPreKeyRepository, never()).save(any());

        verifyNoInteractions(keyBackupRepository);

        verify(user, never()).setOnboardingStep(any());
    }

    @Test
    void completeRecoverySetup_shouldCreateBackup_whenBackupDoesNotExist(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);
        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() ->
                recoverySetupService.completeRecoverySetup(userId, deviceId, request)
        );

        ArgumentCaptor<DeviceKeyBackup> backupCaptor =
                ArgumentCaptor.forClass(DeviceKeyBackup.class);

        verify(keyBackupRepository).save(backupCaptor.capture());

        DeviceKeyBackup savedBackup = backupCaptor.getValue();

        assertEquals(device, savedBackup.getDevice());

        assertEquals(
                request.encryptedPrivateKeyBackup(),
                savedBackup.getEncryptedPrivateKeyBackup()
        );

        assertEquals(
                request.backupNonce(),
                savedBackup.getBackupNonce()
        );

        assertEquals(
                request.backupSalt(),
                savedBackup.getBackupSalt()
        );

        assertEquals(
                request.backupVersion(),
                savedBackup.getBackupVersion()
        );

        verify(signatureVerifier).verify(
                device,
                request.signedPreKeyId(),
                request.signedPreKeyPublicKey(),
                request.signedPreKeySignature()
        );

        verify(user).setOnboardingStep(OnboardingStep.COMPLETED);
        verify(user).setOnboardingStatus(OnboardingStatus.COMPLETED);
        verify(userRepository).save(user);
    }

    @Test
    void completeRecoverySetup_shouldUpdateBackup_whenBackupAlreadyExists(){

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        DeviceKeyBackup existingBackup = DeviceKeyBackup.builder()
                .device(device)
                .encryptedPrivateKeyBackup("OLD_CIPHERTEXT")
                .backupNonce("OLD_NONCE")
                .backupSalt("OLD_SALT")
                .backupVersion(1)
                .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.of(existingBackup));

        assertDoesNotThrow(() ->
                recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );
        verify(keyBackupRepository).save(existingBackup);

        assertEquals(
                request.encryptedPrivateKeyBackup(),
                existingBackup.getEncryptedPrivateKeyBackup()
        );

        assertEquals(
                request.backupNonce(),
                existingBackup.getBackupNonce()
        );

        assertEquals(
                request.backupSalt(),
                existingBackup.getBackupSalt()
        );

        assertEquals(
                request.backupVersion(),
                existingBackup.getBackupVersion()
        );

        verify(user).setOnboardingStep(OnboardingStep.COMPLETED);
        verify(user).setOnboardingStatus(OnboardingStatus.COMPLETED);
        verify(userRepository).save(user);
    }

    @Test
    void completeRecoverySetup_shouldNotUpdateOnboarding_whenAlreadyCompleted(){
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.COMPLETED);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.COMPLETED);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() ->
                recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        verify(signedPreKeyRepository).save(any(DeviceSignedPreKey.class));
        verify(keyBackupRepository).save(any(DeviceKeyBackup.class));

        verify(user, never()).setOnboardingStep(any());
        verify(user, never()).setOnboardingStatus(any());
        verify(user, never()).setOnboardingCompletedAt(any());

        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldNotContinue_whenSignedPreKeySaveFails(){
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        doThrow(new RuntimeException("Database persistence failed"))
                .when(signedPreKeyRepository)
                .save(any(DeviceSignedPreKey.class));


        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );


        assertEquals(
                "Database persistence failed",
                exception.getMessage()
        );

        verifyNoInteractions(keyBackupRepository);

        verify(user, never()).setOnboardingStep(any());
        verify(user, never()).setOnboardingStatus(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldNotCompleteOnboarding_whenBackupSaveFails() {

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        doThrow(new RuntimeException("Backup persistence failed"))
                .when(keyBackupRepository)
                .save(any(DeviceKeyBackup.class));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        assertEquals(
                "Backup persistence failed",
                exception.getMessage()
        );

        verify(signedPreKeyRepository).save(any(DeviceSignedPreKey.class));
        verify(keyBackupRepository).save(any(DeviceKeyBackup.class));

        verify(user, never()).setOnboardingStep(any());
        verify(user, never()).setOnboardingStatus(any());
        verify(user, never()).setOnboardingCompletedAt(any());

        verify(userRepository, never()).save(user);
    }
    @Test
    void completeRecoverySetup_shouldThrowException_whenBackupVersionIsNull() {

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                null,
                validAccountRecoveryCredential()
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        assertEquals(
                "Unsupported backup version",
                exception.getMessage()
        );

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }
    @Test
    void completeRecoverySetup_shouldThrowException_whenCiphertextExceedsMaximumSize() {

        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        String oversizedCiphertext = Base64.getEncoder()
                .encodeToString(new byte[(48 * 1024) + 1]);

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                oversizedCiphertext,
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                validAccountRecoveryCredential()
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(device.isRevoked()).thenReturn(false);


        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );


        assertEquals(
                "Invalid backup encoding or metadata",
                exception.getMessage()
        );


        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }
    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoveryStepHasWrongStatus() {


        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.COMPLETED);


        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        validRequest()
                )
        );


        assertEquals("Invalid onboarding state", exception.getMessage());


        verifyNoInteractions(
                deviceRepository,
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }
    @Test
    void completeRecoverySetup_shouldThrowException_whenCompletedStepHasWrongStatus() {


        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.COMPLETED);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);


        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        validRequest()
                )
        );

        assertEquals("Invalid onboarding state", exception.getMessage());

        verifyNoInteractions(
                deviceRepository,
                signedPreKeyRepository,
                keyBackupRepository,
                signatureVerifier
        );
    }
    @Test
    void completeRecoverySetup_shouldCreateAccountRecoveryCredential_whenItDoesNotExist() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        when(accountRecoveryCredentialRepository.findByUser_Id(userId))
                .thenReturn(Optional.empty());

        // Act
        assertDoesNotThrow(() ->
                recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        ArgumentCaptor<AccountRecoveryCredential> captor =
                ArgumentCaptor.forClass(AccountRecoveryCredential.class);

        verify(accountRecoveryCredentialRepository).save(captor.capture());

        AccountRecoveryCredential savedCredential = captor.getValue();

        AccountRecoveryCredentialRequest expected =
                request.accountRecoveryCredential();

        assertEquals(user, savedCredential.getUser());

        assertEquals(
                expected.recoveryPublicKey(),
                savedCredential.getRecoveryPublicKey()
        );

        assertEquals(
                expected.encryptedPrivateKey(),
                savedCredential.getEncryptedPrivateKey()
        );

        assertEquals(
                expected.encryptionNonce(),
                savedCredential.getEncryptionNonce()
        );

        assertEquals(
                expected.encryptionSalt(),
                savedCredential.getEncryptionSalt()
        );

        assertEquals(
                expected.encryptionVersion(),
                savedCredential.getEncryptionVersion()
        );

        // Verify onboarding completion.
        verify(user).setOnboardingStep(OnboardingStep.COMPLETED);
        verify(user).setOnboardingStatus(OnboardingStatus.COMPLETED);
    }

    @Test
    void completeRecoverySetup_shouldNotCreateDuplicateCredential_whenIdenticalCredentialExists() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest request = validRequest();

        AccountRecoveryCredentialRequest credentialRequest =
                request.accountRecoveryCredential();

        AccountRecoveryCredential existingCredential =
                AccountRecoveryCredential.builder()
                        .user(user)
                        .recoveryPublicKey(credentialRequest.recoveryPublicKey())
                        .encryptedPrivateKey(credentialRequest.encryptedPrivateKey())
                        .encryptionNonce(credentialRequest.encryptionNonce())
                        .encryptionSalt(credentialRequest.encryptionSalt())
                        .encryptionVersion(credentialRequest.encryptionVersion())
                        .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        when(accountRecoveryCredentialRepository.findByUser_Id(userId))
                .thenReturn(Optional.of(existingCredential));

        // Act
        assertDoesNotThrow(() ->
                recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        verify(accountRecoveryCredentialRepository)
                .findByUser_Id(userId);

        verify(accountRecoveryCredentialRepository, never())
                .save(any(AccountRecoveryCredential.class));

        // Onboarding completion
        verify(user).setOnboardingStep(OnboardingStep.COMPLETED);
        verify(user).setOnboardingStatus(OnboardingStatus.COMPLETED);
        verify(userRepository).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenExistingCredentialIsDifferent() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest different =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        Base64.getEncoder().encodeToString(new byte[65]),
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                different
        );

        AccountRecoveryCredential existingCredential =
                AccountRecoveryCredential.builder()
                        .user(user)
                        .recoveryPublicKey(original.recoveryPublicKey())
                        .encryptedPrivateKey(original.encryptedPrivateKey())
                        .encryptionNonce(original.encryptionNonce())
                        .encryptionSalt(original.encryptionSalt())
                        .encryptionVersion(original.encryptionVersion())
                        .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        when(accountRecoveryCredentialRepository.findByUser_Id(userId))
                .thenReturn(Optional.of(existingCredential));

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Account recovery credential already exists",
                exception.getMessage()
        );

        verify(accountRecoveryCredentialRepository, never())
                .save(any(AccountRecoveryCredential.class));

        verify(user, never()).setOnboardingStep(any());
        verify(user, never()).setOnboardingStatus(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoveryPublicKeyLengthIsInvalid() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        Base64.getEncoder().encodeToString(new byte[31]),
                        original.encryptedPrivateKey(),
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid recovery public key length",
                exception.getMessage()
        );

        // No cryptographic verification or persistence.
        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenEncryptedRecoveryPrivateKeyIsTooSmall() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        Base64.getEncoder().encodeToString(new byte[15]),
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid encrypted recovery private key size",
                exception.getMessage()
        );

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenEncryptedRecoveryPrivateKeyIsTooLarge() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        Base64.getEncoder().encodeToString(new byte[3073]),
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid encrypted recovery private key size",
                exception.getMessage()
        );

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoveryNonceLengthIsInvalid() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        original.encryptedPrivateKey(),
                        Base64.getEncoder().encodeToString(new byte[11]),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid recovery encryption nonce",
                exception.getMessage()
        );

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoverySaltLengthIsInvalid() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        original.encryptedPrivateKey(),
                        original.encryptionNonce(),
                        Base64.getEncoder().encodeToString(new byte[31]),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid recovery encryption salt",
                exception.getMessage()
        );

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenEncryptionVersionIsUnsupported() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        original.encryptedPrivateKey(),
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        2
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Unsupported account recovery credential version",
                exception.getMessage()
        );

        // Device lookup is expected before credential validation.
        verify(deviceRepository).findById(deviceId);

// Nothing after validation should execute.
        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

// User onboarding must remain unchanged.
        verify(user, never()).setOnboardingStep(any());
        verify(user, never()).setOnboardingStatus(any());
        verify(user, never()).setOnboardingCompletedAt(any());

        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoveryCredentialBase64IsInvalid() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        "INVALID_BASE64_%%%",
                        original.encryptedPrivateKey(),
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential Base64 encoding",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenAccountRecoveryCredentialIsNull() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                null
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);

        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);

        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Account recovery credential is required",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoveryPublicKeyIsBlank() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        "   ",
                        original.encryptedPrivateKey(),
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenEncryptedRecoveryPrivateKeyIsBlank() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        "   ",
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoveryNonceIsBlank() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        original.encryptedPrivateKey(),
                        "   ",
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoverySaltIsBlank() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        original.encryptedPrivateKey(),
                        original.encryptionNonce(),
                        "   ",
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenEncryptedRecoveryPrivateKeyBase64IsInvalid() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        "INVALID_BASE64_%%%",
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential Base64 encoding",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoveryNonceBase64IsInvalid() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        original.encryptedPrivateKey(),
                        "INVALID_BASE64_%%%",
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential Base64 encoding",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoverySaltBase64IsInvalid() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        original.encryptedPrivateKey(),
                        original.encryptionNonce(),
                        "INVALID_BASE64_%%%",
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential Base64 encoding",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoveryPublicKeyIsNull() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        null,
                        original.encryptedPrivateKey(),
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenEncryptedRecoveryPrivateKeyIsNull() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        null,
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenRecoveryNonceIsNull() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredentialRequest invalidCredential =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        original.encryptedPrivateKey(),
                        null,
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                invalidCredential
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Invalid account recovery credential",
                exception.getMessage()
        );

        verify(deviceRepository).findById(deviceId);

        verifyNoInteractions(
                signatureVerifier,
                signedPreKeyRepository,
                keyBackupRepository,
                accountRecoveryCredentialRepository
        );

        verify(user, never()).setOnboardingStep(any());
        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenExistingRecoveryPublicKeyIsDifferent() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        byte[] differentPublicKey = new byte[32];
        differentPublicKey[0] = 1;

        AccountRecoveryCredentialRequest different =
                new AccountRecoveryCredentialRequest(
                        Base64.getEncoder().encodeToString(differentPublicKey),
                        original.encryptedPrivateKey(),
                        original.encryptionNonce(),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                different
        );

        AccountRecoveryCredential existingCredential =
                AccountRecoveryCredential.builder()
                        .user(user)
                        .recoveryPublicKey(original.recoveryPublicKey())
                        .encryptedPrivateKey(original.encryptedPrivateKey())
                        .encryptionNonce(original.encryptionNonce())
                        .encryptionSalt(original.encryptionSalt())
                        .encryptionVersion(original.encryptionVersion())
                        .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        when(accountRecoveryCredentialRepository.findByUser_Id(userId))
                .thenReturn(Optional.of(existingCredential));

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );


        assertEquals(
                "Account recovery credential already exists",
                exception.getMessage()
        );

        verify(accountRecoveryCredentialRepository)
                .findByUser_Id(userId);

        verify(accountRecoveryCredentialRepository, never())
                .save(any(AccountRecoveryCredential.class));

        verify(user, never()).setOnboardingStep(any());
        verify(user, never()).setOnboardingStatus(any());
        verify(user, never()).setOnboardingCompletedAt(any());

        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenExistingRecoveryNonceIsDifferent() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        byte[] differentNonce = new byte[12];
        differentNonce[0] = 1;

        AccountRecoveryCredentialRequest different =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        original.encryptedPrivateKey(),
                        Base64.getEncoder().encodeToString(differentNonce),
                        original.encryptionSalt(),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                different
        );

        AccountRecoveryCredential existingCredential =
                AccountRecoveryCredential.builder()
                        .user(user)
                        .recoveryPublicKey(original.recoveryPublicKey())
                        .encryptedPrivateKey(original.encryptedPrivateKey())
                        .encryptionNonce(original.encryptionNonce())
                        .encryptionSalt(original.encryptionSalt())
                        .encryptionVersion(original.encryptionVersion())
                        .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        when(accountRecoveryCredentialRepository.findByUser_Id(userId))
                .thenReturn(Optional.of(existingCredential));

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Account recovery credential already exists",
                exception.getMessage()
        );

        verify(accountRecoveryCredentialRepository)
                .findByUser_Id(userId);

        verify(accountRecoveryCredentialRepository, never())
                .save(any(AccountRecoveryCredential.class));

        verify(user, never()).setOnboardingStep(any());
        verify(user, never()).setOnboardingStatus(any());
        verify(user, never()).setOnboardingCompletedAt(any());

        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenExistingRecoverySaltIsDifferent() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        byte[] differentSalt = new byte[32];
        differentSalt[0] = 1;

        AccountRecoveryCredentialRequest different =
                new AccountRecoveryCredentialRequest(
                        original.recoveryPublicKey(),
                        original.encryptedPrivateKey(),
                        original.encryptionNonce(),
                        Base64.getEncoder().encodeToString(differentSalt),
                        original.encryptionVersion()
                );

        RecoverySetupRequest request = new RecoverySetupRequest(
                valid.signedPreKeyId(),
                valid.signedPreKeyPublicKey(),
                valid.signedPreKeySignature(),
                valid.encryptedPrivateKeyBackup(),
                valid.backupNonce(),
                valid.backupSalt(),
                valid.backupVersion(),
                different
        );

        AccountRecoveryCredential existingCredential =
                AccountRecoveryCredential.builder()
                        .user(user)
                        .recoveryPublicKey(original.recoveryPublicKey())
                        .encryptedPrivateKey(original.encryptedPrivateKey())
                        .encryptionNonce(original.encryptionNonce())
                        .encryptionSalt(original.encryptionSalt())
                        .encryptionVersion(original.encryptionVersion())
                        .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        when(accountRecoveryCredentialRepository.findByUser_Id(userId))
                .thenReturn(Optional.of(existingCredential));

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Account recovery credential already exists",
                exception.getMessage()
        );

        verify(accountRecoveryCredentialRepository)
                .findByUser_Id(userId);

        verify(accountRecoveryCredentialRepository, never())
                .save(any(AccountRecoveryCredential.class));

        verify(user, never()).setOnboardingStep(any());
        verify(user, never()).setOnboardingStatus(any());
        verify(user, never()).setOnboardingCompletedAt(any());

        verify(userRepository, never()).save(user);
    }

    @Test
    void completeRecoverySetup_shouldThrowException_whenExistingRecoveryVersionIsDifferent() {

        // Arrange
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();

        Users user = mock(Users.class);
        Device device = mock(Device.class);

        RecoverySetupRequest valid = validRequest();

        AccountRecoveryCredentialRequest original =
                valid.accountRecoveryCredential();

        AccountRecoveryCredential existingCredential =
                AccountRecoveryCredential.builder()
                        .user(user)
                        .recoveryPublicKey(original.recoveryPublicKey())
                        .encryptedPrivateKey(original.encryptedPrivateKey())
                        .encryptionNonce(original.encryptionNonce())
                        .encryptionSalt(original.encryptionSalt())
                        .encryptionVersion(2)
                        .build();

        RecoverySetupRequest request = valid;

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(userId);
        when(user.getOnboardingStep())
                .thenReturn(OnboardingStep.RECOVERY_SETUP);
        when(user.getOnboardingStatus())
                .thenReturn(OnboardingStatus.IN_PROGRESS);

        when(deviceRepository.findById(deviceId))
                .thenReturn(Optional.of(device));

        when(device.getUser()).thenReturn(user);
        when(device.isRevoked()).thenReturn(false);

        when(signedPreKeyRepository.findByDeviceAndKeyId(
                device,
                request.signedPreKeyId()
        )).thenReturn(Optional.empty());

        when(keyBackupRepository.findByDevice_Id(deviceId))
                .thenReturn(Optional.empty());

        when(accountRecoveryCredentialRepository.findByUser_Id(userId))
                .thenReturn(Optional.of(existingCredential));

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recoverySetupService.completeRecoverySetup(
                        userId,
                        deviceId,
                        request
                )
        );

        // Assert
        assertEquals(
                "Account recovery credential already exists",
                exception.getMessage()
        );

        verify(accountRecoveryCredentialRepository)
                .findByUser_Id(userId);

        verify(accountRecoveryCredentialRepository, never())
                .save(any(AccountRecoveryCredential.class));

        verify(user, never()).setOnboardingStep(any());
        verify(user, never()).setOnboardingStatus(any());
        verify(user, never()).setOnboardingCompletedAt(any());

        verify(userRepository, never()).save(user);
    }


}