package com.distributedratelimiter.management.policy;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public final class PolicyDtos {
    private PolicyDtos() {}

    public record CreateRequest(
            @NotBlank String name,
            @NotNull PolicyAlgorithm algorithm,
            @Min(1) long limit,
            @Min(1) long windowSeconds,
            @Min(1) long capacity,
            @DecimalMin("0.000001") double refillRate,
            @DecimalMin("0.000001") double leakRate) {}

    public record UpdateRequest(
            @NotNull PolicyAlgorithm algorithm,
            @Min(1) long limit,
            @Min(1) long windowSeconds,
            @Min(1) long capacity,
            @DecimalMin("0.000001") double refillRate,
            @DecimalMin("0.000001") double leakRate) {}

    public record Response(UUID id, String name, PolicyAlgorithm algorithm, PolicyStatus status,
                           long limit, long windowSeconds, long capacity, double refillRate,
                           double leakRate, long version, Instant updatedAt) {
        static Response from(RateLimitPolicyEntity entity) {
            return new Response(entity.getId(), entity.getName(), entity.getAlgorithm(), entity.getStatus(),
                    entity.getLimitValue(), entity.getWindowSeconds(), entity.getCapacity(),
                    entity.getRefillRate(), entity.getLeakRate(), entity.getVersion(), entity.getUpdatedAt());
        }
    }
}
