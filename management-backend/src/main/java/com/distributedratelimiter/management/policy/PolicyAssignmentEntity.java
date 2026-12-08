package com.distributedratelimiter.management.policy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "policy_assignments")
public class PolicyAssignmentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID applicationId;

    @Column
    private UUID environmentId;

    @Column(nullable = false)
    private UUID policyId;

    @Column(nullable = false, length = 200)
    private String endpointPattern;

    @Column(nullable = false, length = 30)
    private String keyStrategy;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected PolicyAssignmentEntity() {
    }

    public PolicyAssignmentEntity(UUID applicationId, UUID environmentId, UUID policyId,
                                  String endpointPattern, String keyStrategy) {
        this.applicationId = applicationId;
        this.environmentId = environmentId;
        this.policyId = policyId;
        this.endpointPattern = endpointPattern;
        this.keyStrategy = keyStrategy;
    }

    public UUID getId() { return id; }
    public UUID getApplicationId() { return applicationId; }
    public UUID getEnvironmentId() { return environmentId; }
    public UUID getPolicyId() { return policyId; }
    public String getEndpointPattern() { return endpointPattern; }
    public String getKeyStrategy() { return keyStrategy; }
    public Instant getCreatedAt() { return createdAt; }
}
