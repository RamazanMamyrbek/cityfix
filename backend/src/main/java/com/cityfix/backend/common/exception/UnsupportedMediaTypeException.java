package com.cityfix.backend.common.exception;

import org.springframework.http.HttpStatus;

public class UnsupportedMediaTypeException extends CityFixException {

    public UnsupportedMediaTypeException(String message) {
        super(HttpStatus.UNSUPPORTED_MEDIA_TYPE, message);
    }
}
