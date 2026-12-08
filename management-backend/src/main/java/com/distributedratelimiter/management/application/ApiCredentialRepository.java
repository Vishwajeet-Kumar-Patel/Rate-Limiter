package com.distributedratelimiter.management.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiCredentialRepository extends JpaRepository<ApiCredentialEntity, UUID> {
    List<ApiCredentialEntity> findAllByApplicationIdOrderByCreatedAtDesc(UUID applicationId);
    Optional<ApiCredentialEntity> findByIdAndApplicationId(UUID id, UUID applicationId);
    List<ApiCredentialEntity> findAllByKeyPrefixAndRevokedAtIsNull(String keyPrefix);
}
