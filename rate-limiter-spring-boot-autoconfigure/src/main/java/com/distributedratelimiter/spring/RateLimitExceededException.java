package com.distributedratelimiter.spring;

import com.distributedratelimiter.core.RateLimitDecision;

public final class RateLimitExceededException extends RuntimeException {
    private final long retryAfterSeconds;
    private final long limit;
    private final long remaining;
    private final long resetEpochSeconds;

    public RateLimitExceededException(RateLimitDecision decision) {
        super("Rate limit exceeded");
        this.retryAfterSeconds = Math.max(1, (long) Math.ceil(decision.retryAfter().toMillis() / 1000d));
        this.limit = decision.limit();
        this.remaining = decision.remaining();
        this.resetEpochSeconds = decision.resetAt().getEpochSecond();
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }

    public long getLimit() { return limit; }
    public long getRemaining() { return remaining; }
    public long getResetEpochSeconds() { return resetEpochSeconds; }
}
