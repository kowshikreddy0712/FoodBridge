package com.foodbridge.common.api;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(
    Instant timestamp,
    int status,
    String error,
    String message,
    String path,
    List<FieldError> fieldErrors
) {
    public ApiErrorResponse {
        fieldErrors = List.copyOf(fieldErrors);
    }

    public record FieldError(String field, String message) {}
}
