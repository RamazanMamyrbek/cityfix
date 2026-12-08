package com.cityfix.backend.common.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenException extends CityFixException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
