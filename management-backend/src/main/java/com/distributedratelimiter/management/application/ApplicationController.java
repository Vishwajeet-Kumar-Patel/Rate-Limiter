package com.distributedratelimiter.management.application;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {
    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @GetMapping
    public List<ApplicationDtos.ApplicationResponse> list() { return service.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApplicationDtos.ApplicationResponse create(
            @Valid @RequestBody ApplicationDtos.CreateRequest request) {
        return service.create(request);
    }

    @GetMapping("/{applicationId}/environments")
    public List<ApplicationDtos.EnvironmentResponse> environments(@PathVariable UUID applicationId) {
        return service.environments(applicationId);
    }

    @PostMapping("/{applicationId}/environments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationDtos.EnvironmentResponse addEnvironment(
            @PathVariable UUID applicationId,
            @Valid @RequestBody ApplicationDtos.EnvironmentRequest request) {
        return service.addEnvironment(applicationId, request);
    }
}
