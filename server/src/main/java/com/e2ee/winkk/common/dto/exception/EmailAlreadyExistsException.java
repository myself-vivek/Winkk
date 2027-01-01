package com.e2ee.winkk.common.dto.exception;

public class EmailAlreadyExistsException extends RuntimeException{
    public EmailAlreadyExistsException(){
        super("This email already exists, Take another email");
    }
}
