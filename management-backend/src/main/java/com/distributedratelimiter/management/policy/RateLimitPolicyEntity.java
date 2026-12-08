package com.distributedratelimiter.management.policy;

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
@Table(name = "rate_limit_policies")
public class RateLimitPolicyEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PolicyAlgorithm algorithm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PolicyStatus status = PolicyStatus.ACTIVE;

    @Column(nullable = false)
    private long limitValue;

    @Column(nullable = false)
    private long windowSeconds;

    @Column(nullable = false)
    private long capacity;

    @Column(nullable = false)
    private double refillRate;

    @Column(nullable = false)
    private double leakRate;

    @Column(nullable = false)
    private long version = 1;

    @Column(nullable = false)
    private Instant updatedAt;

    protected RateLimitPolicyEntity() {
    }

    public RateLimitPolicyEntity(String name, PolicyAlgorithm algorithm, long limitValue,
                                 long windowSeconds, long capacity, double refillRate, double leakRate) {
        this.name = name;
        this.algorithm = algorithm;
        this.limitValue = limitValue;
        this.windowSeconds = windowSeconds;
        this.capacity = capacity;
        this.refillRate = refillRate;
        this.leakRate = leakRate;
        this.updatedAt = Instant.now();
    }

    public void update(PolicyAlgorithm algorithm, long limitValue, long windowSeconds,
                       long capacity, double refillRate, double leakRate) {
        this.algorithm = algorithm;
        this.limitValue = limitValue;
        this.windowSeconds = windowSeconds;
        this.capacity = capacity;
        this.refillRate = refillRate;
        this.leakRate = leakRate;
        this.version++;
        this.updatedAt = Instant.now();
    }

    public void archive() {
        this.status = PolicyStatus.ARCHIVED;
        this.version++;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public PolicyAlgorithm getAlgorithm() { return algorithm; }
    public PolicyStatus getStatus() { return status; }
    public long getLimitValue() { return limitValue; }
    public long getWindowSeconds() { return windowSeconds; }
    public long getCapacity() { return capacity; }
    public double getRefillRate() { return refillRate; }
    public double getLeakRate() { return leakRate; }
    public long getVersion() { return version; }
    public Instant getUpdatedAt() { return updatedAt; }
}
