package com.distributedratelimiter.management.application;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnvironmentRepository extends JpaRepository<EnvironmentEntity, UUID> {
    List<EnvironmentEntity> findAllByApplicationIdOrderByName(UUID applicationId);
    boolean existsByApplicationIdAndNameIgnoreCase(UUID applicationId, String name);
    boolean existsByIdAndApplicationId(UUID id, UUID applicationId);
}
