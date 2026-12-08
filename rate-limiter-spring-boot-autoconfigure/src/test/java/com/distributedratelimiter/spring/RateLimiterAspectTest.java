package com.distributedratelimiter.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.distributedratelimiter.core.RateLimitDecision;
import com.distributedratelimiter.core.RateLimiterAlgorithm;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.time.Instant;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;

class RateLimiterAspectTest {
    @Test
    void failOpenContinuesWhenRedisIsUnavailable() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.proceed()).thenReturn("continued");
        RateLimited annotation = Fixture.class.getDeclaredMethod("limited")
                .getAnnotation(RateLimited.class);
        RateLimitKeyResolver resolver = (point, ignored) -> "key";
        RateLimiterAlgorithm unavailable = (request, policy) -> {
            throw new RedisConnectionFailureException("offline");
        };
        var aspect = new RateLimiterAspect(resolver, unavailable, new SimpleMeterRegistry(), true);

        assertEquals("continued", aspect.enforce(joinPoint, annotation));
    }

    @Test
    void failClosedReturnsExplicitBackendUnavailableFailure() throws NoSuchMethodException {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        RateLimited annotation = Fixture.class.getDeclaredMethod("limited")
                .getAnnotation(RateLimited.class);
        RateLimitKeyResolver resolver = (point, ignored) -> "key";
        RateLimiterAlgorithm unavailable = (request, policy) -> {
            throw new RedisConnectionFailureException("offline");
        };
        var aspect = new RateLimiterAspect(resolver, unavailable, new SimpleMeterRegistry(), false);

        assertThrows(RateLimitBackendUnavailableException.class,
                () -> aspect.enforce(joinPoint, annotation));
    }

    @Test
    void reportsLimitMetadataToDecisionException() {
        var decision = RateLimitDecision.rejected(
                7, 0, Duration.ofMillis(1200), Instant.ofEpochSecond(10), "LIMIT");

        var exception = new RateLimitExceededException(decision);

        assertEquals(2, exception.getRetryAfterSeconds());
        assertEquals(7, exception.getLimit());
        assertEquals(10, exception.getResetEpochSeconds());
    }

    static class Fixture {
        @RateLimited
        public void limited() {
        }
    }
}
