package com.e2ee.winkk.realtimeGateway.message.dto.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;


public record ProfileSetupRequest(
        @NotBlank(message = "First name is required")
        @Size(max = 50, message = "First name cannot exceed 50 characters")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 50, message = "Last name cannot exceed 50 characters")
        String lastName,

        @Size(max = 250, message = "Bio cannot exceed 250 characters")
        String bio,

        @Size(max = 500, message = "Invalid profile picture key")
        String profilePictureKey
) {
}
