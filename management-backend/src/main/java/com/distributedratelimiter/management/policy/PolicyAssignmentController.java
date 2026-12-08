package com.distributedratelimiter.management.policy;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1/applications/{applicationId}/assignments")
public class PolicyAssignmentController {
    private final PolicyAssignmentService service;

    public PolicyAssignmentController(PolicyAssignmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<PolicyAssignmentDtos.Response> list(@PathVariable UUID applicationId) {
        return service.list(applicationId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public PolicyAssignmentDtos.Response create(
            @PathVariable UUID applicationId,
            @Valid @RequestBody PolicyAssignmentDtos.CreateRequest request) {
        return service.create(applicationId, request);
    }

    @DeleteMapping("/{assignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public void delete(@PathVariable UUID applicationId, @PathVariable UUID assignmentId) {
        service.delete(applicationId, assignmentId);
    }
}
