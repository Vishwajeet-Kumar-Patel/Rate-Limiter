package com.distributedratelimiter.core;

public interface RateLimiterAlgorithm {
    RateLimitDecision evaluate(RateLimitRequest request, RateLimitPolicy policy);
}
