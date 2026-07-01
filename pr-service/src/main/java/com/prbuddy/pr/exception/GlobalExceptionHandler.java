package com.prbuddy.pr.exception;

import feign.FeignException;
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
 * GlobalExceptionHandler — Centralized Error Handling
 *
 * WHY THIS CLASS EXISTS:
 * Without this, Spring Boot returns ugly default error pages or inconsistent JSON.
 * This class catches exceptions across ALL controllers and returns clean,
 * predictable error responses.
 *
 * KEY ANNOTATION:
 * - @RestControllerAdvice: Combines @ControllerAdvice + @ResponseBody.
 *   It tells Spring: "This class handles exceptions from all controllers.
 *   Return the response body as JSON."
 *
 * HOW IT WORKS:
 * 1. Controller throws an exception (or Spring throws one, like validation errors).
 * 2. Spring looks for an @ExceptionHandler method that matches the exception type.
 * 3. That method builds a clean error response and returns it.
 *
 * ERROR RESPONSE FORMAT:
 * {
 *   "status": 400,
 *   "error": "Bad Request",
 *   "message": "owner: must not be blank",
 *   "timestamp": "2026-05-20T17:00:00Z"
 * }
 *
 * This is consistent, machine-readable, and helpful for debugging.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles validation errors from @Valid.
     *
     * WHEN THIS IS TRIGGERED:
     * When a request body fails validation (e.g., "owner" is blank),
     * Spring throws MethodArgumentNotValidException BEFORE the controller method runs.
     *
     * We extract the field error messages and return them in a readable format.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        // Collect all field error messages into one string
        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        log.warn("Validation failed: {}", message);

        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * Handles Feign client errors (GitHub API or Analysis Service errors).
     *
     * WHEN THIS IS TRIGGERED:
     * When any Feign client call returns a non-2xx status code, Feign throws FeignException.
     *
     * PHASE 4 UPDATE:
     * We now have TWO Feign clients: GitHubPrClient and AnalysisClient.
     * We check the request URL to determine which service failed and
     * return appropriately specific error messages.
     *
     * GITHUB API errors:
     *   - 404: PR not found (wrong owner/repo/number)
     *   - 401: Bad or missing GitHub token
     *   - 403: Rate limit exceeded
     *
     * ANALYSIS SERVICE errors:
     *   - 400: Validation failed (our data didn't match the contract)
     *   - 5xx: Analysis service is down or crashed
     */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> handleFeignException(FeignException ex) {
        int statusCode = ex.status();
        String requestUrl = ex.request() != null ? ex.request().url() : "";
        String message;

        if (requestUrl.contains("api.github.com")) {
            // ----- GitHub API errors -----
            if (statusCode == 404) {
                message = "Pull request not found. Please check the owner, repo, and PR number.";
            } else if (statusCode == 401) {
                message = "GitHub authentication failed. Please check your GITHUB_TOKEN.";
            } else if (statusCode == 403) {
                message = "GitHub API rate limit exceeded or access denied. Try again later.";
            } else {
                message = "GitHub API error: " + ex.getMessage();
            }
            log.error("GitHub API error (status {}): {}", statusCode, ex.getMessage());
        } else {
            // ----- Analysis Service errors (or any other internal service) -----
            if (statusCode == 400) {
                message = "Analysis service rejected the request. This is likely an internal data mapping error.";
            } else {
                message = "Analysis service error (status " + statusCode + "). The service may be unavailable.";
            }
            log.error("Analysis service error (status {}): {}", statusCode, ex.getMessage());
        }

        HttpStatus httpStatus = HttpStatus.resolve(statusCode);
        if (httpStatus == null) {
            httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
        }

        return buildErrorResponse(httpStatus, message);
    }

    /**
     * Catches any unexpected exception that wasn't handled above.
     *
     * This is the "safety net" — it prevents stack traces from leaking to the client.
     * Always log the full exception for debugging, but return a generic message.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);

        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. Please try again."
        );
    }

    /**
     * Builds a consistent error response body.
     */
    private ResponseEntity<Map<String, Object>> buildErrorResponse(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("timestamp", Instant.now().toString());

        return new ResponseEntity<>(body, status);
    }
}
