package com.e2ee.winkk.realtimeGateway.message.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record RecoverySetupRequest(

        @NotNull
        @Positive
        Integer signedPreKeyId,

        @NotBlank
        @Size(max = 128)
        String signedPreKeyPublicKey,

        @NotBlank
        @Size(max = 128)
        String signedPreKeySignature,

        @NotBlank
        @Size(max = 65536)
        String encryptedPrivateKeyBackup,

        @NotBlank
        @Size(max = 32)
        String backupNonce,

        @NotBlank
        @Size(max = 64)
        String backupSalt,

        @NotNull
        @Positive
        Integer backupVersion,

        @NotNull
        @Valid
        AccountRecoveryCredentialRequest accountRecoveryCredential
) {
}
