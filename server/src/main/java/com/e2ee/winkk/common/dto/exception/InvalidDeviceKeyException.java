package com.e2ee.winkk.common.dto.exception;

public class InvalidDeviceKeyException extends RuntimeException
{
    public InvalidDeviceKeyException(String message){
        super(message);
    }
}
