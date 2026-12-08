package com.distributedratelimiter.core;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RateLimiterAlgorithmTest {
    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void tokenBucketSupportsBurstThenRefills() {
        var limiter = new TokenBucketRateLimiter();
        var policy = RateLimitPolicy.tokenBucket(3, 1);

        assertTrue(limiter.evaluate(new RateLimitRequest("user", 3, START), policy).allowed());
        var rejected = limiter.evaluate(new RateLimitRequest("user", START.plusMillis(500)), policy);
        assertFalse(rejected.allowed());
        assertEquals(Duration.ofMillis(500), rejected.retryAfter());
        assertTrue(limiter.evaluate(new RateLimitRequest("user", START.plusSeconds(1)), policy).allowed());
    }

    @Test
    void slidingWindowRejectsRequestsAboveLimit() {
        var limiter = new SlidingWindowRateLimiter();
        var policy = RateLimitPolicy.slidingWindow(2, Duration.ofSeconds(10));

        assertTrue(limiter.evaluate(new RateLimitRequest("client", START), policy).allowed());
        assertTrue(limiter.evaluate(new RateLimitRequest("client", START.plusSeconds(1)), policy).allowed());
        var rejected = limiter.evaluate(new RateLimitRequest("client", START.plusSeconds(2)), policy);

        assertFalse(rejected.allowed());
        assertEquals("SLIDING_WINDOW_EXHAUSTED", rejected.rejectionReason());
        assertEquals(Duration.ofSeconds(13), rejected.retryAfter());
    }

    @Test
    void leakyBucketDrainsBeforeAcceptingMore() {
        var limiter = new LeakyBucketRateLimiter();
        var policy = RateLimitPolicy.leakyBucket(2, 1);

        assertTrue(limiter.evaluate(new RateLimitRequest("client", 2, START), policy).allowed());
        assertFalse(limiter.evaluate(new RateLimitRequest("client", START), policy).allowed());
        assertTrue(limiter.evaluate(new RateLimitRequest("client", START.plusSeconds(1)), policy).allowed());
    }

    @Test
    void requestAndPolicyRejectInvalidValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new RateLimitRequest("", START));
        assertThrows(IllegalArgumentException.class,
                () -> RateLimitPolicy.slidingWindow(0, Duration.ofSeconds(1)));
        assertThrows(IllegalArgumentException.class,
                () -> RateLimitPolicy.slidingWindow(1, Duration.ofNanos(1)));
    }

    @Test
    void slidingWindowKeepsFractionalWeightAndCalculatesWaitToQuota() {
        var limiter = new SlidingWindowRateLimiter();
        var policy = RateLimitPolicy.slidingWindow(2, Duration.ofSeconds(10));
        limiter.evaluate(new RateLimitRequest("client", 2, START), policy);

        var rejected = limiter.evaluate(new RateLimitRequest("client", START.plusSeconds(1)), policy);

        assertFalse(rejected.allowed());
        assertEquals(Duration.ofSeconds(14), rejected.retryAfter());
        assertEquals(START.plusSeconds(15), rejected.resetAt());
    }

    @Test
    void slidingWindowDoesNotMoveStateBackwardsForOlderTimestamp() {
        var limiter = new SlidingWindowRateLimiter();
        var policy = RateLimitPolicy.slidingWindow(2, Duration.ofSeconds(10));
        limiter.evaluate(new RateLimitRequest("client", START.plusSeconds(20)), policy);

        var rejected = limiter.evaluate(new RateLimitRequest("client", START), policy);

        assertFalse(rejected.allowed());
        assertEquals("OUT_OF_ORDER_TIMESTAMP", rejected.rejectionReason());
    }

    @Test
    void tokenBucketRejectsUnfulfillablePermitRequest() {
        var limiter = new TokenBucketRateLimiter();

        assertThrows(IllegalArgumentException.class, () -> limiter.evaluate(
                new RateLimitRequest("client", 4, START), RateLimitPolicy.tokenBucket(3, 1)));
    }
}
