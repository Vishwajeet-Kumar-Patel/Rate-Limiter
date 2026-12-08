package com.distributedratelimiter.spring;

import org.aspectj.lang.ProceedingJoinPoint;

@FunctionalInterface
public interface RateLimitKeyResolver {
    String resolve(ProceedingJoinPoint joinPoint, RateLimited annotation);
}
