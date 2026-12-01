package com.e2ee.winkk.common.dto.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiError {

    private String errorCode;
    private String errorMessage;
    private int httpStatus;

    private Map<String, String> fieldErrors;
}
