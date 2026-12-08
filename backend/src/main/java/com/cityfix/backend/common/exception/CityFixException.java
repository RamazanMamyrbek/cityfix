package com.cityfix.backend.common.exception;

import org.springframework.http.HttpStatus;

public abstract class CityFixException extends RuntimeException {

    private final HttpStatus status;

    protected CityFixException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
