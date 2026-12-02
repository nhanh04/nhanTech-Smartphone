package com.nhantech.store.common.api;

import com.nhantech.store.common.api.CorrelationIdFilter;
import java.time.Instant;
import org.slf4j.MDC;

/**
 * Standard API response wrapper used across all modules.
 */
public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        String correlationId,
        Instant timestamp) {
    public static <T> ApiResponse<T> ok(T data) {
        return ok("Thành công", data);
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(
                true,
                message,
                data,
                MDC.get(CorrelationIdFilter.MDC_KEY),
                Instant.now());
    }
}
