package com.e2ee.winkk.keyService.service.impl;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.authService.repository.UserRepository;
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
import com.e2ee.winkk.keyService.service.RecoverySetupService;
import com.e2ee.winkk.keyService.service.SignedPreKeySignatureVerifier;
import com.e2ee.winkk.realtimeGateway.message.dto.request.AccountRecoveryCredentialRequest;
import com.e2ee.winkk.realtimeGateway.message.dto.request.RecoverySetupRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecoverySetupServiceImpl implements RecoverySetupService {

    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final DeviceSignedPreKeyRepository signedPreKeyRepository;
    private final DeviceKeyBackupRepository keyBackupRepository;
    private final SignedPreKeySignatureVerifier signatureVerifier;
    private final AccountRecoveryCredentialRepository accountRecoveryCredentialRepository;


    @Override
    @Transactional
    public void completeRecoverySetup(UUID userId, UUID deviceId, RecoverySetupRequest request) {

        if(userId == null || deviceId == null || request == null){
            throw new IllegalArgumentException("Invalid recovery setup request");
        }

        Users user = userRepository.findById(userId).orElseThrow(() ->
                new IllegalStateException("Authenticated user not found"));

        boolean recoveryStep = user.getOnboardingStep() == OnboardingStep.RECOVERY_SETUP
                && user.getOnboardingStatus() == OnboardingStatus.IN_PROGRESS;

        boolean alreadyCompleted = user.getOnboardingStep() == OnboardingStep.COMPLETED
                        && user.getOnboardingStatus() == OnboardingStatus.COMPLETED;

        if(!recoveryStep && !alreadyCompleted){
            throw new IllegalStateException("Invalid onboarding state");
        }

        Device device = deviceRepository.findById(deviceId).orElseThrow(() ->
                new IllegalStateException("Device not found"));

        if(!userId.equals(device.getUser().getId())){
            throw new IllegalArgumentException("Device does not belong to user");
        }

        if (device.isRevoked()) {
            throw new IllegalArgumentException("Device has been revoked");
        }

        validateBackupEncoding(request);
        validateAccountRecoveryCredential(request.accountRecoveryCredential());

        if(!Integer.valueOf(1).equals(request.backupVersion())){
            throw new IllegalArgumentException("Unsupported backup version");
        }

        signatureVerifier.verify(
                device,
                request.signedPreKeyId(),
                request.signedPreKeyPublicKey(),
                request.signedPreKeySignature()
        );

        DeviceSignedPreKey signedPreKey = signedPreKeyRepository
                .findByDeviceAndKeyId(device, request.signedPreKeyId())
                .orElse(null);

        if(signedPreKey == null){
            signedPreKey = DeviceSignedPreKey.builder()
                    .device(device)
                    .keyId(request.signedPreKeyId())
                    .publicKey(request.signedPreKeyPublicKey())
                    .signature(request.signedPreKeySignature())
                    .active(true)
                    .build();
        } else {

            if(!Objects.equals(
                    signedPreKey.getPublicKey(),
                    request.signedPreKeyPublicKey()
            ) || !Objects.equals(
                    signedPreKey.getSignature(),
                    request.signedPreKeySignature()
            )) {
                throw new IllegalArgumentException(
                        "Signed prekey ID already exists"
                );
            }
        }

        signedPreKeyRepository.save(signedPreKey);

        DeviceKeyBackup backup = keyBackupRepository.findByDevice_Id(deviceId)
                .orElseGet(DeviceKeyBackup::new);

        backup.setDevice(device);
        backup.setEncryptedPrivateKeyBackup(request.encryptedPrivateKeyBackup());
        backup.setBackupNonce(request.backupNonce());
        backup.setBackupSalt(request.backupSalt());
        backup.setBackupVersion(request.backupVersion());

        keyBackupRepository.save(backup);
        persistAccountRecoveryCredential(user, request.accountRecoveryCredential());

        if (!alreadyCompleted) {
            user.setOnboardingStep(OnboardingStep.COMPLETED);
            user.setOnboardingStatus(OnboardingStatus.COMPLETED);
            user.setOnboardingCompletedAt(LocalDateTime.now());

            userRepository.save(user);
        }

        log.info(
                "Recovery setup completed for userId={} deviceId={}",
                userId,
                deviceId
        );
    }

    private void validateBackupEncoding(RecoverySetupRequest request){
        try{
            byte[] ciphertext = Base64.getDecoder().decode(request.encryptedPrivateKeyBackup());

            byte[] nonce = Base64.getDecoder().decode(request.backupNonce());

            byte[] salt = Base64.getDecoder().decode(request.backupSalt());

            if(ciphertext.length < 16 || ciphertext.length > 48 * 1024){
                throw new IllegalArgumentException("Invalid encrypted backup size");
            }

            if(nonce.length != 12){
                throw new IllegalArgumentException("Invalid backup nonce");
            }

            if(salt.length != 32){
                throw new IllegalArgumentException("Invalid backup salt");
            }
        } catch (IllegalArgumentException e){
            throw new IllegalArgumentException(
                    "Invalid backup encoding or metadata"
            );
        }
    }

    private void validateAccountRecoveryCredential(AccountRecoveryCredentialRequest request){
        if(request == null){
            throw new IllegalArgumentException("Account recovery credential is required");
        }

        if (!Integer.valueOf(1).equals(request.encryptionVersion())) {
            throw new IllegalArgumentException("Unsupported account recovery credential version");
        }

        if(
                request.recoveryPublicKey() == null || request.recoveryPublicKey().isBlank() ||
               request.encryptedPrivateKey() == null || request.encryptedPrivateKey().isBlank()
                || request.encryptionNonce() == null || request.encryptionNonce().isBlank()
                || request.encryptionSalt() == null || request.encryptionSalt().isBlank()
        ){
            throw new IllegalArgumentException("Invalid account recovery credential");
        }

        byte[] publicKey;
        byte[] encryptedPrivateKey;
        byte[] nonce;
        byte[] salt;

        try{
            publicKey = Base64.getDecoder().decode(request.recoveryPublicKey());
            encryptedPrivateKey = Base64.getDecoder().decode(request.encryptedPrivateKey());
            nonce = Base64.getDecoder().decode(request.encryptionNonce());
            salt = Base64.getDecoder().decode(request.encryptionSalt());
        } catch (IllegalArgumentException e){
            throw new IllegalArgumentException
                    ("Invalid account recovery credential Base64 encoding", e);
        }

        if(publicKey.length != 32){
            throw new IllegalArgumentException("Invalid recovery public key length");
        }
        if(encryptedPrivateKey.length < 16 || encryptedPrivateKey.length> 3072){
            throw new IllegalArgumentException("Invalid encrypted recovery private key size");
        }

        if(nonce.length != 12){
            throw new IllegalArgumentException("Invalid recovery encryption nonce");
        }

        if(salt.length != 32){
            throw new IllegalArgumentException("Invalid recovery encryption salt");
        }
    }

    private void persistAccountRecoveryCredential(Users users,
                                                  AccountRecoveryCredentialRequest request){

        AccountRecoveryCredential existing = accountRecoveryCredentialRepository
                .findByUser_Id(users.getId()).orElse(null);

        if(existing != null){
            boolean identical = Objects.equals(
                    existing.getRecoveryPublicKey(), request.recoveryPublicKey()
            ) && Objects.equals(
                  existing.getEncryptedPrivateKey(), request.encryptedPrivateKey()
            ) && Objects.equals(
                    existing.getEncryptionNonce(), request.encryptionNonce()
            ) && Objects.equals(
                    existing.getEncryptionSalt(), request.encryptionSalt()
            ) && Objects.equals(
                    existing.getEncryptionVersion(), request.encryptionVersion()
            );

            if(!identical){
                throw new IllegalArgumentException("Account recovery credential already exists");
            }
            return;
        }

        AccountRecoveryCredential credential = AccountRecoveryCredential.builder()
                .user(users)
                .recoveryPublicKey(request.recoveryPublicKey())
                .encryptedPrivateKey(request.encryptedPrivateKey())
                .encryptionNonce(request.encryptionNonce())
                .encryptionSalt(request.encryptionSalt())
                .encryptionVersion(request.encryptionVersion())
                .build();

        accountRecoveryCredentialRepository.save(credential);
    }
}
