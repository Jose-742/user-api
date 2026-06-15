package com.shipay.user_api.exception;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponse(

        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors

) {

    public ErrorResponse(int status, String error, String message) {
        this(LocalDateTime.now(), status, error, message, null);
    }

    public ErrorResponse(int status, String error, String message, Map<String, String> fieldErrors) {
        this(LocalDateTime.now(), status, error, message, fieldErrors);
    }
}
