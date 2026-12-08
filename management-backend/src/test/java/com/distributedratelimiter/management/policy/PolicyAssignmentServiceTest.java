package com.distributedratelimiter.management.policy;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.distributedratelimiter.management.application.ApplicationRepository;
import com.distributedratelimiter.management.application.EnvironmentRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PolicyAssignmentServiceTest {
    @Mock
    private PolicyAssignmentRepository assignments;
    @Mock
    private ApplicationRepository applications;
    @Mock
    private EnvironmentRepository environments;
    @Mock
    private RateLimitPolicyRepository policies;
    @InjectMocks
    private PolicyAssignmentService service;

    @Test
    void doesNotAllowEnvironmentFromAnotherApplication() {
        UUID appId = UUID.randomUUID();
        UUID policyId = UUID.randomUUID();
        UUID environmentId = UUID.randomUUID();
        when(applications.existsById(appId)).thenReturn(true);
        when(policies.existsById(policyId)).thenReturn(true);
        when(environments.existsByIdAndApplicationId(environmentId, appId)).thenReturn(false);

        var request = new PolicyAssignmentDtos.CreateRequest(
                policyId, environmentId, "/api/orders/**", "IP");

        assertThrows(ResponseStatusException.class, () -> service.create(appId, request));
    }

    @Test
    void rejectsMissingPolicy() {
        UUID appId = UUID.randomUUID();
        UUID policyId = UUID.randomUUID();
        when(applications.existsById(appId)).thenReturn(true);
        when(policies.existsById(policyId)).thenReturn(false);

        var request = new PolicyAssignmentDtos.CreateRequest(
                policyId, null, "/api/orders/**", "IP");

        assertThrows(ResponseStatusException.class, () -> service.create(appId, request));
    }
}
