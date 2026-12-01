package com.e2ee.winkk.common.advice;

import com.e2ee.winkk.common.dto.api.ApiResponse;
import com.e2ee.winkk.common.dto.exception.ApiError;
import com.e2ee.winkk.common.dto.exception.EmailAlreadyExistsException;
import com.e2ee.winkk.common.dto.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(value = ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleResourceNotFoundException(ResourceNotFoundException ex){
        String errorCode = ex.getResourceName().toUpperCase()+"_NOT_FOUND";

        ApiError apiError = ApiError.builder()
                .errorCode(errorCode)
                .errorMessage(ex.getMessage())
                .httpStatus(HttpStatus.NOT_FOUND.value())
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.failure(apiError));
    }

    @ExceptionHandler(value = EmailAlreadyExistsException.class)
    public ResponseEntity<ApiResponse<Void>> handleEmailAlreadyExistsException(EmailAlreadyExistsException ex){
        ApiError apiError = ApiError.builder()
                .errorCode("EMAIL_ALREADY_EXISTS")
                .errorMessage(ex.getMessage())
                .httpStatus(HttpStatus.CONFLICT.value())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.failure(apiError));
    }

    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex){

        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(errors -> fieldErrors.put(
                        errors.getField(),
                        errors.getDefaultMessage()
                ));

        ApiError apiError = ApiError.builder()
                .errorCode("INVALID_ARGUMENTS")
                .errorMessage("Request validation failed")
                .httpStatus(HttpStatus.BAD_REQUEST.value())
                .fieldErrors(fieldErrors)
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.failure(apiError));
    }

}
