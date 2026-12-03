package com.nhantech.store.common.api;

import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.common.security.AccessDeniedAuditEvent;
import com.nhantech.store.common.security.AuthPrincipal;
import com.nhantech.store.common.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Global exception handler returning consistent ErrorResponse payloads.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ApplicationEventPublisher eventPublisher;

    public GlobalExceptionHandler(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ErrorResponse> handleAppException(
        AppException ex,
        HttpServletRequest request
    ) {
        ErrorCode code = ex.getErrorCode();
        ErrorResponse body = ErrorResponse.of(
            code.name(),
            ex.getMessage(),
            ex.getDetails(),
            request.getRequestURI(),
            MDC.get(CorrelationIdFilter.MDC_KEY)
        );
        return ResponseEntity.status(code.getStatus()).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
        MethodArgumentNotValidException ex,
        HttpServletRequest request
    ) {
        Map<String, String> details = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            details.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        ErrorCode code = ErrorCode.VALIDATION_ERROR;
        ErrorResponse body = ErrorResponse.of(
            code.name(),
            code.getDefaultMessage(),
            details,
            request.getRequestURI(),
            MDC.get(CorrelationIdFilter.MDC_KEY)
        );
        return ResponseEntity.status(code.getStatus()).body(body);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
        MethodArgumentTypeMismatchException ex,
        HttpServletRequest request
    ) {
        ErrorCode code = ErrorCode.BAD_REQUEST;
        ErrorResponse body = ErrorResponse.of(
            code.name(),
            "Tham số '" + ex.getName() + "' không hợp lệ",
            Map.of(),
            request.getRequestURI(),
            MDC.get(CorrelationIdFilter.MDC_KEY)
        );
        return ResponseEntity.status(code.getStatus()).body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(
        HttpMessageNotReadableException ex,
        HttpServletRequest request
    ) {
        ErrorCode code = ErrorCode.BAD_REQUEST;
        ErrorResponse body = ErrorResponse.of(
            code.name(),
            "Dữ liệu JSON không đúng định dạng",
            Map.of(),
            request.getRequestURI(),
            MDC.get(CorrelationIdFilter.MDC_KEY)
        );
        return ResponseEntity.status(code.getStatus()).body(body);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
        AccessDeniedException ex,
        HttpServletRequest request
    ) {
        AuthPrincipal principal = SecurityUtils.currentPrincipal().orElse(null);
        eventPublisher.publishEvent(new AccessDeniedAuditEvent(
            principal != null ? principal.userId() : null,
            principal != null ? principal.email() : "ANONYMOUS",
            request.getRequestURI(),
            request.getMethod(),
            request.getRemoteAddr()
        ));
        ErrorCode code = ErrorCode.FORBIDDEN;
        ErrorResponse body = ErrorResponse.of(
            code.name(),
            code.getDefaultMessage(),
            Map.of(),
            request.getRequestURI(),
            MDC.get(CorrelationIdFilter.MDC_KEY)
        );
        return ResponseEntity.status(code.getStatus()).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(
        Exception ex,
        HttpServletRequest request
    ) {
        log.error("Unhandled error at {} [correlationId={}]",
            request.getRequestURI(), MDC.get(CorrelationIdFilter.MDC_KEY), ex);
        ErrorCode code = ErrorCode.INTERNAL_ERROR;
        ErrorResponse body = ErrorResponse.of(
            code.name(),
            code.getDefaultMessage(),
            Map.of(),
            request.getRequestURI(),
            MDC.get(CorrelationIdFilter.MDC_KEY)
        );
        return ResponseEntity.status(code.getStatus()).body(body);
    }
}
