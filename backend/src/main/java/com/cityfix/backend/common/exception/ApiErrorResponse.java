package com.cityfix.backend.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiErrorResponse(
        int status,
        String message,
        Map<String, String> fieldErrors
) {

    public static ApiErrorResponse of(int status, String message) {
        return new ApiErrorResponse(status, message, null);
    }

    public static ApiErrorResponse of(int status, String message, Map<String, String> fieldErrors) {
        return new ApiErrorResponse(status, message, fieldErrors);
    }
}
