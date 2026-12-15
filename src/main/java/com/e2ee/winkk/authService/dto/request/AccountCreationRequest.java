package com.e2ee.winkk.authService.dto.request;

import com.e2ee.winkk.deviceService.dto.request.DeviceRegistrationRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record AccountCreationRequest(
        @NotNull
        String reservationId,
        @NotBlank
        @Email(message = "Not a valid Email")
        String email,
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
                message = "Password must contain at least 8 characters, one uppercase, one lowercase, one digit and one special character"
        )
        @NotBlank(message = "Password cannot be empty")
        @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$%^&+=!]).+$",
                message = "Password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character"
        )
        String password,

        @NotNull @Valid
        DeviceRegistrationRequest deviceRequest,

        @NotNull @Valid
        SessionInfoRequest sessionInfoRequest
) {
}
