package com.e2ee.winkk.authService.dto.request;

import jakarta.validation.constraints.Size;

public record SessionInfoRequest(
        @Size(max = 255) String activeTabId,
        @Size(max = 255) String browserName,
        @Size(max = 255) String browserVersion,
        @Size(max = 255) String osName,
        @Size(max = 255) String osVersion
) {
}
