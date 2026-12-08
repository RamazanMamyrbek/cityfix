package com.cityfix.backend.common.exception;

import org.springframework.http.HttpStatus;

public class PayloadTooLargeException extends CityFixException {

    public PayloadTooLargeException(String message) {
        super(HttpStatus.PAYLOAD_TOO_LARGE, message);
    }
}
