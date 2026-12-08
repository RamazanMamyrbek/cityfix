package com.cityfix.backend.common.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends CityFixException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
