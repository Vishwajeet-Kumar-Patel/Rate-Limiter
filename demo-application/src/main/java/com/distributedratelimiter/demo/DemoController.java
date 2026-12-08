package com.distributedratelimiter.demo;

import com.distributedratelimiter.core.AlgorithmType;
import com.distributedratelimiter.spring.RateLimited;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoController {
    @GetMapping("/api/limited")
    @RateLimited(capacity = 3, refillRate = 0.1, algorithm = AlgorithmType.TOKEN_BUCKET, key = "demo-client")
    public Map<String, String> limited(@RequestParam(defaultValue = "ok") String value) {
        return Map.of("status", "allowed", "value", value);
    }
}
