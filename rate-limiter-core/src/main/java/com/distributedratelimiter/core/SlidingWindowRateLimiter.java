package com.distributedratelimiter.core;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SlidingWindowRateLimiter implements RateLimiterAlgorithm {
    private final Map<String, State> states = new ConcurrentHashMap<>();

    @Override
    public RateLimitDecision evaluate(RateLimitRequest request, RateLimitPolicy policy) {
        requireAlgorithm(policy, AlgorithmType.SLIDING_WINDOW);
        State state = states.computeIfAbsent(request.key(), ignored -> new State());
        synchronized (state) {
            long windowMillis = policy.window().toMillis();
            if (request.permits() > policy.limit()) {
                throw new IllegalArgumentException("permits cannot exceed sliding-window limit");
            }
            long currentWindow = Math.floorDiv(request.timestamp().toEpochMilli(), windowMillis);
            if (state.window != Long.MIN_VALUE && currentWindow < state.window) {
                return RateLimitDecision.rejected(policy.limit(), 0, policy.window(),
                        request.timestamp().plus(policy.window()), "OUT_OF_ORDER_TIMESTAMP");
            }
            if (state.window != currentWindow) {
                if (state.window == currentWindow - 1) {
                    state.previousCount = state.currentCount;
                } else {
                    state.previousCount = 0;
                }
                state.currentCount = 0;
                state.window = currentWindow;
            }
            long windowStartMillis = currentWindow * windowMillis;
            long elapsedMillis = request.timestamp().toEpochMilli() - windowStartMillis;
            double overlap = 1d - (elapsedMillis / (double) windowMillis);
            double weightedCount = state.currentCount + state.previousCount * overlap;
            long requested = request.permits();
            Instant resetAt = Instant.ofEpochMilli(windowStartMillis + windowMillis);
            if (weightedCount + requested <= policy.limit()) {
                state.currentCount += requested;
                return RateLimitDecision.allowed(policy.limit(),
                        Math.max(0, (long) Math.floor(policy.limit() - weightedCount - requested)), resetAt);
            }
            long waitMillis;
            if (state.currentCount + requested > policy.limit()) {
                long boundaryWait = Math.max(0, resetAt.toEpochMilli() - request.timestamp().toEpochMilli());
                double nextWindowDeficit = Math.max(0, state.currentCount + requested - policy.limit());
                long fadeWait = state.currentCount == 0 ? 0
                        : (long) Math.ceil(nextWindowDeficit * windowMillis / state.currentCount);
                waitMillis = boundaryWait + fadeWait;
            } else if (state.previousCount > 0) {
                waitMillis = (long) Math.ceil(
                        (weightedCount + requested - policy.limit()) * windowMillis / state.previousCount);
            } else {
                waitMillis = resetAt.toEpochMilli() - request.timestamp().toEpochMilli();
            }
            Duration retryAfter = Duration.ofMillis(Math.max(1, waitMillis));
            return RateLimitDecision.rejected(policy.limit(),
                    Math.max(0, (long) Math.floor(policy.limit() - weightedCount)), retryAfter,
                    request.timestamp().plus(retryAfter),
                    "SLIDING_WINDOW_EXHAUSTED");
        }
    }

    private static void requireAlgorithm(RateLimitPolicy policy, AlgorithmType expected) {
        if (policy.algorithm() != expected) {
            throw new IllegalArgumentException("Expected " + expected + " policy");
        }
    }

    private static final class State {
        private long window = Long.MIN_VALUE;
        private long currentCount;
        private long previousCount;
    }
}
