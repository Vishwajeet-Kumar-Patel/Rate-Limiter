package com.distributedratelimiter.core;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class LeakyBucketRateLimiter implements RateLimiterAlgorithm {
    private final Map<String, State> states = new ConcurrentHashMap<>();

    @Override
    public RateLimitDecision evaluate(RateLimitRequest request, RateLimitPolicy policy) {
        requireAlgorithm(policy, AlgorithmType.LEAKY_BUCKET);
        if (request.permits() > policy.capacity()) {
            throw new IllegalArgumentException("permits cannot exceed bucket capacity");
        }
        State state = states.computeIfAbsent(request.key(),
                ignored -> new State(0, request.timestamp()));
        synchronized (state) {
            double elapsedSeconds = Math.max(0,
                    Duration.between(state.updatedAt, request.timestamp()).toNanos() / 1_000_000_000d);
            state.backlog = Math.max(0, state.backlog - elapsedSeconds * policy.leakRate());
            state.updatedAt = request.timestamp();
            double nextBacklog = state.backlog + request.permits();
            if (nextBacklog <= policy.capacity()) {
                state.backlog = nextBacklog;
                Duration drainTime = secondsToDuration(state.backlog / policy.leakRate());
                return RateLimitDecision.allowed(policy.capacity(),
                        Math.max(0, policy.capacity() - (long) Math.ceil(state.backlog)),
                        request.timestamp().plus(drainTime));
            }
            Duration retryAfter = secondsToDuration(
                    (nextBacklog - policy.capacity()) / policy.leakRate());
            return RateLimitDecision.rejected(policy.capacity(),
                    Math.max(0, policy.capacity() - (long) Math.ceil(state.backlog)),
                    retryAfter, request.timestamp().plus(retryAfter),
                    "LEAKY_BUCKET_OVERFLOW");
        }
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
        private double backlog;
        private Instant updatedAt;

        private State(double backlog, Instant updatedAt) {
            this.backlog = backlog;
            this.updatedAt = updatedAt;
        }
    }
}
