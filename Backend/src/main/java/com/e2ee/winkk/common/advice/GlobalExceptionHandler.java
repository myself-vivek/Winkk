package com.e2ee.winkk.common.advice;

import com.e2ee.winkk.common.dto.api.ApiResponse;
import com.e2ee.winkk.common.dto.exception.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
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

    @ExceptionHandler(value = InvalidDeviceKeyException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidDeviceKeyException(InvalidDeviceKeyException ex){
        ApiError apiError = ApiError.builder()
                .errorCode("INVALID_DEVICE_KEY")
                .errorMessage(ex.getMessage())
                .httpStatus(HttpStatus.BAD_REQUEST.value())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.failure(apiError));
    }

    @ExceptionHandler(value = DeviceAlreadyExits.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidDeviceException(DeviceAlreadyExits ex){
        ApiError apiError = ApiError.builder()
                .errorCode("DEVICE_ALREADY_EXITS")
                .errorMessage(ex.getMessage())
                .httpStatus(HttpStatus.BAD_REQUEST.value())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.failure(apiError));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentialException(BadCredentialsException ex){
        ApiError apiError = ApiError.builder()
                .errorCode("INVALID_CREDENTIALS")
                .errorMessage(ex.getMessage())
                .httpStatus(HttpStatus.UNAUTHORIZED.value())
                .build();

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.failure(apiError));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgumentException(IllegalArgumentException ex){
        ApiError apiError = ApiError.builder()
                .errorCode("INVALID_ARGUMENT")
                .errorMessage(ex.getMessage())
                .httpStatus(HttpStatus.BAD_REQUEST.value())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.failure(apiError));
    }
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalStateException(IllegalStateException ex){
        ApiError apiError = ApiError.builder()
                .errorCode("INVALID_STATE")
                .errorMessage(ex.getMessage())
                .httpStatus(HttpStatus.CONFLICT.value())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.failure(apiError));
    }
}
