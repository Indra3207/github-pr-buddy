package com.prbuddy.analysis.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * GlobalExceptionHandler — Centralized Error Handling for Analysis Service
 *
 * WHY THIS CLASS EXISTS:
 * Same purpose as the one in pr-service — catches exceptions and returns
 * clean, consistent error responses instead of ugly stack traces.
 *
 * This service is simpler than pr-service (no Feign calls, no database),
 * so we only need handlers for:
 *   1. Validation errors (bad request body)
 *   2. Unexpected errors (safety net)
 *
 * ERROR RESPONSE FORMAT (same as pr-service for consistency):
 * {
 *   "status": 400,
 *   "error": "Bad Request",
 *   "message": "title: must not be blank",
 *   "timestamp": "2026-05-21T13:00:00Z"
 * }
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles validation errors from @Valid.
     * Triggered when required fields are missing or invalid.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        log.warn("Validation failed: {}", message);

        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * Catches any unexpected exception.
     * Logs the full stack trace but returns a generic message to the caller.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);

        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred during analysis."
        );
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("timestamp", Instant.now().toString());

        return new ResponseEntity<>(body, status);
    }
}
