package com.e2ee.winkk.common.dto.api;

import com.e2ee.winkk.common.dto.exception.ApiError;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDateTime;

@Data
public class ApiResponse <T>{

    @JsonFormat(pattern = "HH:mm:ss dd-MM-yyyy")
    LocalDateTime timestamp;

    private T data;

    private ApiError apiError;

    ApiResponse(){
        this.timestamp = LocalDateTime.now();
    }

    public ApiResponse(T data, ApiError apiError){
        this();
        this.data = data;
        this.apiError = apiError;
    }
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(data, null);
    }

    public static <T> ApiResponse<T> failure(ApiError error) {
        return new ApiResponse<>(null, error);
    }
}
