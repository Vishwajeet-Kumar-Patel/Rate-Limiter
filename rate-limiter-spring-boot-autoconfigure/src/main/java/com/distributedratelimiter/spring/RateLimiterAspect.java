package com.distributedratelimiter.spring;

import com.distributedratelimiter.core.LeakyBucketRateLimiter;
import com.distributedratelimiter.core.RateLimitDecision;
import com.distributedratelimiter.core.RateLimitPolicy;
import com.distributedratelimiter.core.RateLimitRequest;
import com.distributedratelimiter.core.RateLimiterAlgorithm;
import com.distributedratelimiter.core.SlidingWindowRateLimiter;
import com.distributedratelimiter.core.TokenBucketRateLimiter;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.dao.DataAccessException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

@Aspect
@Order(Ordered.HIGHEST_PRECEDENCE)
public final class RateLimiterAspect {
    private final Map<com.distributedratelimiter.core.AlgorithmType, RateLimiterAlgorithm> algorithms =
            new EnumMap<>(com.distributedratelimiter.core.AlgorithmType.class);
    private final RateLimitKeyResolver keyResolver;
    private final MeterRegistry meterRegistry;
    private final boolean failOpen;

    public RateLimiterAspect(RateLimitKeyResolver keyResolver, RateLimiterAlgorithm redisAlgorithm,
                             MeterRegistry meterRegistry, boolean failOpen) {
        this.keyResolver = keyResolver;
        this.meterRegistry = meterRegistry;
        this.failOpen = failOpen;
        algorithms.put(com.distributedratelimiter.core.AlgorithmType.TOKEN_BUCKET, new TokenBucketRateLimiter());
        algorithms.put(com.distributedratelimiter.core.AlgorithmType.SLIDING_WINDOW, new SlidingWindowRateLimiter());
        algorithms.put(com.distributedratelimiter.core.AlgorithmType.LEAKY_BUCKET, new LeakyBucketRateLimiter());
        if (redisAlgorithm != null) {
            algorithms.replaceAll((algorithm, fallback) -> redisAlgorithm);
        }
    }

    @Around("@annotation(rateLimited)")
    public Object enforce(ProceedingJoinPoint joinPoint, RateLimited rateLimited) throws Throwable {
        RateLimitPolicy policy = switch (rateLimited.algorithm()) {
            case TOKEN_BUCKET -> RateLimitPolicy.tokenBucket(rateLimited.capacity(), rateLimited.refillRate());
            case SLIDING_WINDOW -> RateLimitPolicy.slidingWindow(rateLimited.limit(),
                    Duration.ofSeconds(rateLimited.windowSeconds()));
            case LEAKY_BUCKET -> RateLimitPolicy.leakyBucket(rateLimited.capacity(), rateLimited.leakRate());
        };
        long start = System.nanoTime();
        RateLimitDecision decision;
        try {
            decision = algorithms.get(rateLimited.algorithm()).evaluate(
                    new RateLimitRequest(keyResolver.resolve(joinPoint, rateLimited), Instant.now()), policy);
        } catch (DataAccessException exception) {
            record(rateLimited, "backend_error", start);
            if (failOpen) {
                return joinPoint.proceed();
            }
            throw new RateLimitBackendUnavailableException(exception);
        } catch (RuntimeException exception) {
            record(rateLimited, "error", start);
            throw exception;
        }
        record(rateLimited, decision.allowed() ? "allowed" : "rejected", start);
        if (!decision.allowed()) {
            throw new RateLimitExceededException(decision);
        }
        return joinPoint.proceed();
    }

    private void record(RateLimited annotation, String outcome, long startNanos) {
        if (meterRegistry == null) {
            return;
        }
        String algorithm = annotation.algorithm().name().toLowerCase(java.util.Locale.ROOT);
        meterRegistry.counter("rate.limiter.decisions",
                "algorithm", algorithm, "outcome", outcome).increment();
        Timer.builder("rate.limiter.evaluation")
                .tag("algorithm", algorithm)
                .register(meterRegistry)
                .record(System.nanoTime() - startNanos, java.util.concurrent.TimeUnit.NANOSECONDS);
    }
}
