package com.distributedratelimiter.spring;

import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RateLimitExceptionHandler {
    @ExceptionHandler(RateLimitBackendUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleBackendUnavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "status", HttpStatus.SERVICE_UNAVAILABLE.value(),
                        "title", "Rate-limit backend unavailable",
                        "detail", "The request could not be evaluated because the rate-limit backend is unavailable."));
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<Map<String, Object>> handle(RateLimitExceededException exception) {
        long retryAfter = Math.max(1, exception.getRetryAfterSeconds());
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, Long.toString(retryAfter));
        headers.set("X-RateLimit-Limit", Long.toString(exception.getLimit()));
        headers.set("X-RateLimit-Remaining", Long.toString(exception.getRemaining()));
        headers.set("X-RateLimit-Reset", Long.toString(exception.getResetEpochSeconds()));
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .headers(headers)
                .body(Map.of(
                        "status", HttpStatus.TOO_MANY_REQUESTS.value(),
                        "title", "Rate limit exceeded",
                        "retryAfterSeconds", retryAfter));
    }
}
