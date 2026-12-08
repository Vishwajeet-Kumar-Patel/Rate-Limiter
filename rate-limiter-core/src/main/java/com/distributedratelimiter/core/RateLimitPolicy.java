package com.distributedratelimiter.core;

import java.time.Duration;
import java.util.Objects;

public record RateLimitPolicy(
        AlgorithmType algorithm,
        long limit,
        Duration window,
        long capacity,
        double refillRate,
        double leakRate) {

    public RateLimitPolicy {
        Objects.requireNonNull(algorithm, "algorithm must not be null");
        Objects.requireNonNull(window, "window must not be null");
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        if (window.isZero() || window.isNegative() || window.toMillis() == 0) {
            throw new IllegalArgumentException("window must be at least one millisecond");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        if (!Double.isFinite(refillRate) || refillRate <= 0) {
            throw new IllegalArgumentException("refillRate must be finite and positive");
        }
        if (!Double.isFinite(leakRate) || leakRate <= 0) {
            throw new IllegalArgumentException("leakRate must be finite and positive");
        }
    }

    public static RateLimitPolicy tokenBucket(long capacity, double refillRate) {
        return new RateLimitPolicy(
                AlgorithmType.TOKEN_BUCKET, capacity, Duration.ofSeconds(1),
                capacity, refillRate, refillRate);
    }

    public static RateLimitPolicy slidingWindow(long limit, Duration window) {
        return new RateLimitPolicy(
                AlgorithmType.SLIDING_WINDOW, limit, window,
                limit, 1, 1);
    }

    public static RateLimitPolicy leakyBucket(long capacity, double leakRate) {
        return new RateLimitPolicy(
                AlgorithmType.LEAKY_BUCKET, capacity, Duration.ofSeconds(1),
                capacity, leakRate, leakRate);
    }
}
