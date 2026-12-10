package com.plusqk.audioeditor.server.exception;

import java.time.LocalDateTime;

public record ApiError(
        String message,
        String error,
        int status,
        LocalDateTime timestamp
) {
    public static ApiError of(String message, String error, int status) {
        return new ApiError(
                message,
                error,
                status,
                LocalDateTime.now()
        );
    }
}
