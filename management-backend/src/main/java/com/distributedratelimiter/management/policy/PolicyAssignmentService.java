package com.distributedratelimiter.management.policy;

import com.distributedratelimiter.management.application.ApplicationRepository;
import com.distributedratelimiter.management.application.EnvironmentRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PolicyAssignmentService {
    private final PolicyAssignmentRepository assignments;
    private final ApplicationRepository applications;
    private final EnvironmentRepository environments;
    private final RateLimitPolicyRepository policies;

    public PolicyAssignmentService(PolicyAssignmentRepository assignments,
                                   ApplicationRepository applications,
                                   EnvironmentRepository environments,
                                   RateLimitPolicyRepository policies) {
        this.assignments = assignments;
        this.applications = applications;
        this.environments = environments;
        this.policies = policies;
    }

    @Transactional(readOnly = true)
    public List<PolicyAssignmentDtos.Response> list(UUID applicationId) {
        requireApplication(applicationId);
        return assignments.findAllByApplicationIdOrderByCreatedAt(applicationId).stream()
                .map(PolicyAssignmentDtos.Response::from).toList();
    }

    @Transactional
    public PolicyAssignmentDtos.Response create(UUID applicationId,
                                                PolicyAssignmentDtos.CreateRequest request) {
        requireApplication(applicationId);
        if (!policies.existsById(request.policyId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Policy not found");
        }
        if (request.environmentId() != null
                && !environments.existsByIdAndApplicationId(request.environmentId(), applicationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Environment not found for application");
        }
        PolicyAssignmentEntity assignment = assignments.save(new PolicyAssignmentEntity(
                applicationId, request.environmentId(), request.policyId(),
                request.endpointPattern(), request.keyStrategy()));
        return PolicyAssignmentDtos.Response.from(assignment);
    }

    @Transactional
    public void delete(UUID applicationId, UUID assignmentId) {
        requireApplication(applicationId);
        PolicyAssignmentEntity assignment = assignments.findById(assignmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Policy assignment not found"));
        if (!assignment.getApplicationId().equals(applicationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Policy assignment not found");
        }
        assignments.delete(assignment);
    }

    private void requireApplication(UUID id) {
        if (!applications.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        }
    }
}
