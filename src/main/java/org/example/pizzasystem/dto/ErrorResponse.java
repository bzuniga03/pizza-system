package org.example.pizzasystem.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        String message,
        int status,
        String error,
        String path,
        Instant timestamp,
        List<FieldError> fieldErrors
) {
    public record FieldError(String field, String message) {
    }

    public static ErrorResponse of(String message, int status, String error, String path) {
        return new ErrorResponse(message, status, error, path, Instant.now(), null);
    }

    public static ErrorResponse of(String message, int status, String error, String path, List<FieldError> fieldErrors) {
        return new ErrorResponse(message, status, error, path, Instant.now(), fieldErrors);
    }
}
