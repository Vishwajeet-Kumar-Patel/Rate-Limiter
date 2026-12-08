package com.distributedratelimiter.redis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.distributedratelimiter.core.RateLimitPolicy;
import com.distributedratelimiter.core.RateLimitRequest;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

class RedisRateLimiterTest {
    @Test
    void slowRefillBucketUsesRetentionLongerThanTimeToRefill() {
        ScriptCapturingRedisTemplate redis = new ScriptCapturingRedisTemplate(
                List.of(0L, 0L, 1_500L, 2_000L));
        RedisRateLimiter limiter = new RedisRateLimiter(redis, "test:");
        var policy = RateLimitPolicy.tokenBucket(10, 0.1);

        var decision = limiter.evaluate(new RateLimitRequest("user-1", Instant.EPOCH), policy);

        assertFalse(decision.allowed());
        assertEquals(1_500L, decision.retryAfter().toMillis());
        assertEquals("101", redis.arguments[3]);
        assertEquals(64, redis.keys.get(0).length() - "test:".length());
        assertEquals("1970-01-01T00:00:02Z", decision.resetAt().toString());
    }

    private static final class ScriptCapturingRedisTemplate extends StringRedisTemplate {
        private final List<Long> result;
        private List<String> keys;
        private Object[] arguments;

        private ScriptCapturingRedisTemplate(List<Long> result) {
            this.result = result;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T execute(RedisScript<T> script, List<String> keys, Object... args) {
            this.keys = keys;
            this.arguments = args;
            return (T) result;
        }
    }
}
