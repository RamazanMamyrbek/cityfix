package com.cityfix.backend.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends CityFixException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
