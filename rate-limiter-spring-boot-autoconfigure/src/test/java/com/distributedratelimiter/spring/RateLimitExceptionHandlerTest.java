package com.distributedratelimiter.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.time.Duration;
import java.time.Instant;

class RateLimitExceptionHandlerTest {
    @Test
    void returnsTooManyRequestsWithRetryHeader() {
        var exception = new RateLimitExceededException(
                com.distributedratelimiter.core.RateLimitDecision.rejected(
                        10, 0, Duration.ofSeconds(3), Instant.ofEpochSecond(1234), "LIMIT"));
        var response = new RateLimitExceptionHandler().handle(exception);

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
        assertEquals("3", response.getHeaders().getFirst("Retry-After"));
        assertEquals("10", response.getHeaders().getFirst("X-RateLimit-Limit"));
        assertEquals("1234", response.getHeaders().getFirst("X-RateLimit-Reset"));
        assertEquals(3L, response.getBody().get("retryAfterSeconds"));
    }
}
