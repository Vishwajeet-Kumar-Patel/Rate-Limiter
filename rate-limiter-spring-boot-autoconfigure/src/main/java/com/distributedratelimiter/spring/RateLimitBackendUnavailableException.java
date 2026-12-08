package com.distributedratelimiter.spring;

public final class RateLimitBackendUnavailableException extends RuntimeException {
    public RateLimitBackendUnavailableException(Throwable cause) {
        super("Rate-limit state backend is unavailable", cause);
    }
}
