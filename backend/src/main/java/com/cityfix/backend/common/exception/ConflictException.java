package com.cityfix.backend.common.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends CityFixException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
