package com.distributedratelimiter.core;

import java.time.Instant;
import java.util.Objects;

public record RateLimitRequest(String key, long permits, Instant timestamp) {
    public RateLimitRequest {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
        if (key.isBlank()) {
            throw new IllegalArgumentException("key must not be blank");
        }
        if (permits <= 0) {
            throw new IllegalArgumentException("permits must be positive");
        }
    }

    public RateLimitRequest(String key, Instant timestamp) {
        this(key, 1, timestamp);
    }
}
