package com.e2ee.winkk.common.dto.exception;

public class DeviceAlreadyExits extends RuntimeException{
    public DeviceAlreadyExits(String message){
        super(message);
    }
}
