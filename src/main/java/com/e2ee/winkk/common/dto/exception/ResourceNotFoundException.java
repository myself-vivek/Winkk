package com.e2ee.winkk.common.dto.exception;

import lombok.Getter;

@Getter
public class ResourceNotFoundException extends RuntimeException{
    private final String resourceName;
    private final Object identifier;
    public ResourceNotFoundException(String resourceName, Object identifier){

        super(resourceName + " not found "+ identifier);
        this.identifier = identifier;
        this.resourceName = resourceName;
    }

}
