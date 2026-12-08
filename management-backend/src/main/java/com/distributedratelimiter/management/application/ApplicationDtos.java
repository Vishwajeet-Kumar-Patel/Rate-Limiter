package com.distributedratelimiter.management.application;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.UUID;

public final class ApplicationDtos {
    private ApplicationDtos() {}

    public record CreateRequest(@NotBlank String name, @NotBlank String ownerEmail) {}

    public record EnvironmentRequest(@NotBlank String name) {}

    public record ApplicationResponse(UUID id, String name, String ownerEmail,
                                      ApplicationStatus status, Instant createdAt) {
        static ApplicationResponse from(ApplicationEntity entity) {
            return new ApplicationResponse(entity.getId(), entity.getName(), entity.getOwnerEmail(),
                    entity.getStatus(), entity.getCreatedAt());
        }
    }

    public record EnvironmentResponse(UUID id, UUID applicationId, String name,
                                      EnvironmentStatus status, Instant createdAt) {
        static EnvironmentResponse from(EnvironmentEntity entity) {
            return new EnvironmentResponse(entity.getId(), entity.getApplicationId(), entity.getName(),
                    entity.getStatus(), entity.getCreatedAt());
        }
    }
}
