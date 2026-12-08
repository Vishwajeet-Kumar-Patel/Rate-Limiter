package com.distributedratelimiter.core;

import java.time.Duration;
import java.time.Instant;

public record RateLimitDecision(
        boolean allowed,
        long limit,
        long remaining,
        Duration retryAfter,
        Instant resetAt,
        String rejectionReason) {

    public static RateLimitDecision allowed(long limit, long remaining, Instant resetAt) {
        return new RateLimitDecision(true, limit, remaining, Duration.ZERO, resetAt, null);
    }

    public static RateLimitDecision rejected(
            long limit, long remaining, Duration retryAfter, Instant resetAt, String reason) {
        return new RateLimitDecision(false, limit, remaining, retryAfter, resetAt, reason);
    }
}
