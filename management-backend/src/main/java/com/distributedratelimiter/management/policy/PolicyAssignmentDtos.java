package com.distributedratelimiter.management.policy;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public final class PolicyAssignmentDtos {
    private PolicyAssignmentDtos() {}

    public record CreateRequest(
            @NotNull UUID policyId,
            UUID environmentId,
            @NotBlank String endpointPattern,
            @NotBlank String keyStrategy) {}

    public record Response(UUID id, UUID applicationId, UUID environmentId, UUID policyId,
                           String endpointPattern, String keyStrategy, Instant createdAt) {
        static Response from(PolicyAssignmentEntity assignment) {
            return new Response(assignment.getId(), assignment.getApplicationId(),
                    assignment.getEnvironmentId(), assignment.getPolicyId(),
                    assignment.getEndpointPattern(), assignment.getKeyStrategy(),
                    assignment.getCreatedAt());
        }
    }
}
