package com.distributedratelimiter.spring;

import org.aspectj.lang.ProceedingJoinPoint;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.distributedratelimiter.redis.RedisRateLimiter;
import com.distributedratelimiter.core.RateLimiterAlgorithm;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;

@AutoConfiguration
@EnableAspectJAutoProxy
@EnableConfigurationProperties(RateLimiterProperties.class)
@ConditionalOnProperty(prefix = "rate-limiter", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RateLimiterAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    RateLimitKeyResolver rateLimitKeyResolver() {
        SpelExpressionParser parser = new SpelExpressionParser();
        DefaultParameterNameDiscoverer parameterNames = new DefaultParameterNameDiscoverer();
        return (ProceedingJoinPoint joinPoint, RateLimited annotation) -> {
            if (annotation.key().isBlank()) {
                return joinPoint.getSignature().toShortString();
            }
            if (!annotation.key().startsWith("#")) {
                return annotation.key();
            }
            if (!(joinPoint.getSignature() instanceof org.aspectj.lang.reflect.MethodSignature signature)) {
                throw new IllegalStateException("SpEL rate-limit keys require a method invocation");
            }
            var method = signature.getMethod();
            var context = new MethodBasedEvaluationContext(
                    joinPoint.getTarget(), method, joinPoint.getArgs(), parameterNames);
            Object value = parser.parseExpression(annotation.key()).getValue(context);
            if (value == null || value.toString().isBlank()) {
                throw new IllegalArgumentException("Rate-limit key expression resolved to an empty value");
            }
            return value.toString();
        };
    }

    @Bean
    @ConditionalOnMissingBean
    RateLimiterAspect rateLimiterAspect(RateLimitKeyResolver keyResolver,
                                        java.util.Optional<RateLimiterAlgorithm> redisAlgorithm,
                                        ObjectProvider<MeterRegistry> meterRegistry,
                                        RateLimiterProperties properties) {
        return new RateLimiterAspect(keyResolver, redisAlgorithm.orElse(null),
                meterRegistry.getIfAvailable(), properties.isFailOpen());
    }

    @Bean
    @ConditionalOnBean(StringRedisTemplate.class)
    @ConditionalOnMissingBean(RateLimiterAlgorithm.class)
    RateLimiterAlgorithm redisRateLimiter(StringRedisTemplate redis, RateLimiterProperties properties) {
        return new RedisRateLimiter(redis, properties.getKeyPrefix());
    }

    @Bean
    @ConditionalOnMissingBean
    RateLimitExceptionHandler rateLimitExceptionHandler() {
        return new RateLimitExceptionHandler();
    }
}
