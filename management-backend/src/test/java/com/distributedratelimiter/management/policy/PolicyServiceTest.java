package com.distributedratelimiter.management.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PolicyServiceTest {
    @Mock
    private RateLimitPolicyRepository repository;

    private PolicyService service;

    @BeforeEach
    void setUp() {
        service = new PolicyService(repository);
    }

    @Test
    void rejectsDuplicatePolicyNames() {
        when(repository.existsByNameIgnoreCase("standard")).thenReturn(true);
        var request = new PolicyDtos.CreateRequest("standard", PolicyAlgorithm.TOKEN_BUCKET,
                10, 1, 10, 10, 10);

        assertThrows(ResponseStatusException.class, () -> service.create(request));
    }

    @Test
    void archivesPolicyAndIncrementsVersion() {
        UUID id = UUID.randomUUID();
        RateLimitPolicyEntity entity = new RateLimitPolicyEntity(
                "standard", PolicyAlgorithm.TOKEN_BUCKET, 10, 1, 10, 10, 10);
        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.archive(id);

        assertEquals(PolicyStatus.ARCHIVED, entity.getStatus());
        assertEquals(2, entity.getVersion());
        verify(repository).save(entity);
    }
}
