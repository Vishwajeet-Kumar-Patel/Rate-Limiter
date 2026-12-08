package com.distributedratelimiter.redis;

import com.distributedratelimiter.core.AlgorithmType;
import com.distributedratelimiter.core.RateLimitDecision;
import com.distributedratelimiter.core.RateLimitPolicy;
import com.distributedratelimiter.core.RateLimitRequest;
import com.distributedratelimiter.core.RateLimiterAlgorithm;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

public final class RedisRateLimiter implements RateLimiterAlgorithm {
    private final StringRedisTemplate redis;
    private final String keyPrefix;
    private final DefaultRedisScript<List> tokenBucketScript;
    private final DefaultRedisScript<List> slidingWindowScript;
    private final DefaultRedisScript<List> leakyBucketScript;

    public RedisRateLimiter(StringRedisTemplate redis, String keyPrefix) {
        this.redis = Objects.requireNonNull(redis, "redis must not be null");
        this.keyPrefix = Objects.requireNonNull(keyPrefix, "keyPrefix must not be null");
        if (keyPrefix.isBlank()) {
            throw new IllegalArgumentException("keyPrefix must not be blank");
        }
        this.tokenBucketScript = script("scripts/token-bucket.lua");
        this.slidingWindowScript = script("scripts/sliding-window.lua");
        this.leakyBucketScript = script("scripts/leaky-bucket.lua");
    }

    @Override
    @SuppressWarnings("unchecked")
    public RateLimitDecision evaluate(RateLimitRequest request, RateLimitPolicy policy) {
        if (policy.algorithm() != AlgorithmType.SLIDING_WINDOW && request.permits() > policy.capacity()) {
            throw new IllegalArgumentException("permits cannot exceed bucket capacity");
        }
        String key = keyPrefix + digest(policy.algorithm() + "|" + policy.limit() + "|"
                + policy.window() + "|" + policy.capacity() + "|" + policy.refillRate() + "|"
                + policy.leakRate() + "|" + request.key());
        String expiry = ttl(policy);
        List<?> result = switch (policy.algorithm()) {
            case TOKEN_BUCKET -> redis.execute(tokenBucketScript, List.of(key),
                    Long.toString(policy.capacity()), Double.toString(policy.refillRate() / 1_000d),
                    Long.toString(request.permits()), expiry);
            case SLIDING_WINDOW -> redis.execute(slidingWindowScript, List.of(key),
                    Long.toString(policy.window().toMillis()), Long.toString(request.permits()),
                    Long.toString(policy.limit()), expiry);
            case LEAKY_BUCKET -> redis.execute(leakyBucketScript, List.of(key),
                    Long.toString(policy.capacity()), Double.toString(policy.leakRate() / 1_000d),
                    Long.toString(request.permits()), expiry);
        };
        if (result == null || result.size() < 4) {
            throw new IllegalStateException("Redis rate-limit script returned an invalid result");
        }
        boolean allowed = number(result, 0) == 1;
        long remaining = number(result, 1);
        Duration retryAfter = Duration.ofMillis(number(result, 2));
        Instant resetAt = Instant.ofEpochMilli(number(result, 3));
        return allowed
                ? RateLimitDecision.allowed(policy.limit(), remaining, resetAt)
                : RateLimitDecision.rejected(policy.limit(), remaining, retryAfter,
                resetAt, policy.algorithm() + "_EXHAUSTED");
    }

    private static String ttl(RateLimitPolicy policy) {
        double retentionSeconds = switch (policy.algorithm()) {
            case TOKEN_BUCKET -> policy.capacity() / policy.refillRate();
            case SLIDING_WINDOW -> policy.window().toMillis() / 500d;
            case LEAKY_BUCKET -> policy.capacity() / policy.leakRate();
        };
        return Long.toString(Math.max(1, (long) Math.ceil(retentionSeconds) + 1));
    }

    private static long number(List<?> result, int index) {
        Object value = result.get(index);
        return value instanceof Number number ? number.longValue() : Long.parseLong(value.toString());
    }

    private static String digest(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static DefaultRedisScript<List> script(String path) {
        DefaultRedisScript<List> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(path));
        script.setResultType(List.class);
        return script;
    }
}
