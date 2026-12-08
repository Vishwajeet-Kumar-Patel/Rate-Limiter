package com.distributedratelimiter.core;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TokenBucketRateLimiter implements RateLimiterAlgorithm {
    private final Map<String, State> states = new ConcurrentHashMap<>();

    @Override
    public RateLimitDecision evaluate(RateLimitRequest request, RateLimitPolicy policy) {
        requireAlgorithm(policy, AlgorithmType.TOKEN_BUCKET);
        if (request.permits() > policy.capacity()) {
            throw new IllegalArgumentException("permits cannot exceed bucket capacity");
        }
        State state = states.computeIfAbsent(request.key(),
                ignored -> new State(policy.capacity(), request.timestamp()));
        synchronized (state) {
            double elapsedSeconds = Math.max(0,
                    Duration.between(state.updatedAt, request.timestamp()).toNanos() / 1_000_000_000d);
            state.tokens = Math.min(policy.capacity(),
                    state.tokens + elapsedSeconds * policy.refillRate());
            state.updatedAt = request.timestamp();
            if (state.tokens >= request.permits()) {
                state.tokens -= request.permits();
                return RateLimitDecision.allowed(policy.capacity(), (long) Math.floor(state.tokens),
                        resetAt(state, policy));
            }
            double missing = request.permits() - state.tokens;
            Duration retryAfter = secondsToDuration(missing / policy.refillRate());
            return RateLimitDecision.rejected(policy.capacity(), (long) Math.floor(state.tokens),
                    retryAfter, request.timestamp().plus(retryAfter), "TOKEN_BUCKET_EXHAUSTED");
        }
    }

    private static Instant resetAt(State state, RateLimitPolicy policy) {
        Duration untilFull = secondsToDuration((policy.capacity() - state.tokens) / policy.refillRate());
        return state.updatedAt.plus(untilFull);
    }

    private static Duration secondsToDuration(double seconds) {
        return Duration.ofNanos((long) Math.ceil(seconds * 1_000_000_000d));
    }

    private static void requireAlgorithm(RateLimitPolicy policy, AlgorithmType expected) {
        if (policy.algorithm() != expected) {
            throw new IllegalArgumentException("Expected " + expected + " policy");
        }
    }

    private static final class State {
        private double tokens;
        private Instant updatedAt;

        private State(double tokens, Instant updatedAt) {
            this.tokens = tokens;
            this.updatedAt = updatedAt;
        }
    }
}
