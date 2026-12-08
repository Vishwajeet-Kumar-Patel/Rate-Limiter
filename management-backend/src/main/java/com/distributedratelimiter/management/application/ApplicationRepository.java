package com.distributedratelimiter.management.application;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<ApplicationEntity, UUID> {
    boolean existsByNameIgnoreCase(String name);
}
