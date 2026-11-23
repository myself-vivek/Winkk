package com.e2ee.v2.common.dto.exception;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ApiError {

    private String errorMessage;
    private int httpStatus;
}
