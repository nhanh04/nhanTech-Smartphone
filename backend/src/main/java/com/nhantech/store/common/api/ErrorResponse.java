package com.nhantech.store.common.api;

import java.time.Instant;
import java.util.Map;

/**
 * Standard error response payload without leaking stack traces or secrets.
 */
public record ErrorResponse(
    boolean success,
    String code,
    String message,
    Map<String, String> details,
    String path,
    String correlationId,
    Instant timestamp
) {
    public static ErrorResponse of(
        String code,
        String message,
        Map<String, String> details,
        String path,
        String correlationId
    ) {
        return new ErrorResponse(
            false,
            code,
            message,
            details == null ? Map.of() : details,
            path,
            correlationId,
            Instant.now()
        );
    }
}
