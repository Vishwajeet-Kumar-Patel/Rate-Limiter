package com.distributedratelimiter.management.application;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.UUID;

public final class ApiCredentialDtos {
    private ApiCredentialDtos() {}

    public record CreateRequest(@NotBlank String name) {}

    public record CreatedResponse(UUID id, String name, String keyPrefix, String secret, Instant createdAt) {}

    public record CredentialResponse(UUID id, String name, String keyPrefix,
                                     Instant createdAt, Instant revokedAt) {
        static CredentialResponse from(ApiCredentialEntity entity) {
            return new CredentialResponse(entity.getId(), entity.getName(), entity.getKeyPrefix(),
                    entity.getCreatedAt(), entity.getRevokedAt());
        }
    }
}
