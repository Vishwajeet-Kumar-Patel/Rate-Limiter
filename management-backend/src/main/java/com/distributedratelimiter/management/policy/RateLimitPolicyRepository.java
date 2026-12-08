package com.distributedratelimiter.management.policy;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RateLimitPolicyRepository extends JpaRepository<RateLimitPolicyEntity, UUID> {
    boolean existsByNameIgnoreCase(String name);
}
