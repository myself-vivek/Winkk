package com.e2ee.v2.common.dto.api;

import com.e2ee.v2.common.dto.exception.ApiError;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDateTime;

@Data
public class ApiResponse <T>{

    @JsonFormat(pattern = "hh:mm:ss dd-MM-yyyy")
    LocalDateTime timestamp;

    private T data;

    private ApiError apiError;

    ApiResponse(){
        this.timestamp = LocalDateTime.now();
    }

    public ApiResponse(T data){
        this();
        this.data = data;
    }

    public ApiResponse(ApiError apiError){
        this();
        this.apiError = apiError;
    }
}
