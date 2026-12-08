package com.distributedratelimiter.management.application;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "api_credentials")
public class ApiCredentialEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID applicationId;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 255)
    private String secretHash;

    @Column(nullable = false, length = 12)
    private String keyPrefix;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column
    private Instant revokedAt;

    protected ApiCredentialEntity() {
    }

    public ApiCredentialEntity(UUID applicationId, String name, String secretHash, String keyPrefix) {
        this.applicationId = applicationId;
        this.name = name;
        this.secretHash = secretHash;
        this.keyPrefix = keyPrefix;
    }

    public void revoke() {
        if (revokedAt == null) {
            revokedAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public UUID getApplicationId() { return applicationId; }
    public String getName() { return name; }
    public String getSecretHash() { return secretHash; }
    public String getKeyPrefix() { return keyPrefix; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getRevokedAt() { return revokedAt; }
}
