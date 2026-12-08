package com.distributedratelimiter.management.application;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "managed_environments")
public class EnvironmentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID applicationId;

    @Column(nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EnvironmentStatus status = EnvironmentStatus.ACTIVE;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected EnvironmentEntity() {
    }

    public EnvironmentEntity(UUID applicationId, String name) {
        this.applicationId = applicationId;
        this.name = name;
    }

    public UUID getId() { return id; }
    public UUID getApplicationId() { return applicationId; }
    public String getName() { return name; }
    public EnvironmentStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
