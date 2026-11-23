package com.e2ee.v2.authService.dto.response;

import java.util.UUID;

public record UserNameResponse(
        boolean result,
        String reservationId
) {
}
