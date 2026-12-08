package com.distributedratelimiter.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;

class RateLimitKeyResolverTest {
    @Test
    void evaluatesSpelAgainstMethodArguments() throws NoSuchMethodException {
        ProceedingJoinPoint joinPoint = org.mockito.Mockito.mock(ProceedingJoinPoint.class);
        MethodSignature signature = org.mockito.Mockito.mock(MethodSignature.class);
        var method = Fixture.class.getDeclaredMethod("limited", String.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new Fixture());
        when(joinPoint.getArgs()).thenReturn(new Object[]{"customer-42"});

        RateLimited annotation = method.getAnnotation(RateLimited.class);
        String key = new RateLimiterAutoConfiguration().rateLimitKeyResolver().resolve(joinPoint, annotation);

        assertEquals("customer-42", key);
    }

    static class Fixture {
        @RateLimited(key = "#customerId")
        public void limited(String customerId) {
        }
    }
}
