package com.cityfix.backend.common.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends CityFixException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
