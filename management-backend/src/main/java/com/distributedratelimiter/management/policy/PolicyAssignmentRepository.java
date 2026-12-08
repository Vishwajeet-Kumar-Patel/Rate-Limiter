package com.distributedratelimiter.management.policy;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PolicyAssignmentRepository extends JpaRepository<PolicyAssignmentEntity, UUID> {
    List<PolicyAssignmentEntity> findAllByApplicationIdOrderByCreatedAt(UUID applicationId);
}
