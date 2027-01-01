package com.e2ee.winkk.realtimeGateway.message.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AccountRecoveryCredentialRequest(

        @NotBlank
        @Size(max = 100)
        String recoveryPublicKey,

        @NotBlank
        @Size(max = 4096)
        String encryptedPrivateKey,

        @NotBlank
        @Size(max = 64)
        String encryptionNonce,

        @NotBlank
        @Size(max = 64)
        String encryptionSalt,

        @NotNull
        @Positive
        Integer encryptionVersion
) {
}
