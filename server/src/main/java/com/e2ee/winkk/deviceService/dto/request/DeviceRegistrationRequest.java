package com.e2ee.winkk.deviceService.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DeviceRegistrationRequest(
        @NotBlank @Size(max = 255)
        String deviceName,
        @Pattern(regexp = "^(web|android|ios|desktop|unknown)$")
        String platform,
        @NotBlank
        String identityPublicKey,
        @NotBlank
        String signupSignature
) {
}
