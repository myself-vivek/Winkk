package com.e2ee.winkk.authService.dto.request;

import com.e2ee.winkk.deviceService.dto.request.DeviceRegistrationRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record AccountCreationRequest(
        @NotNull
        String reservationId,
        @Email(message = "Not a valid Email")
        String email,
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
                message = "Password must contain at least 8 characters, one uppercase, one lowercase, one digit and one special character"
        )
        @Max(value = 30, message = "Way too big password")
        String password,

        @NotNull @Valid
        DeviceRegistrationRequest deviceRequest,

        @NotNull @Valid
        SessionInfoRequest sessionInfoRequest
) {
}
