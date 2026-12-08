package com.distributedratelimiter.spring;

import com.distributedratelimiter.core.AlgorithmType;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimited {
    long limit() default 10;
    long capacity() default 10;
    double refillRate() default 10;
    double leakRate() default 10;
    long windowSeconds() default 1;
    AlgorithmType algorithm() default AlgorithmType.TOKEN_BUCKET;
    String key() default "";
}
