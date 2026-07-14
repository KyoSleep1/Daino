package com.daino.app.controller.exception;

import java.time.OffsetDateTime;
import java.util.List;

public record ApiError(
        String status,
        String message,
        List<String> details,
        String timestamp) {

    public static ApiError of(String message, List<String> details) {
        return new ApiError("error", message, details, OffsetDateTime.now().toString());
    }
}
