package com.distributedratelimiter.management.application;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApplicationService {
    private final ApplicationRepository applications;
    private final EnvironmentRepository environments;

    public ApplicationService(ApplicationRepository applications, EnvironmentRepository environments) {
        this.applications = applications;
        this.environments = environments;
    }

    public List<ApplicationDtos.ApplicationResponse> list() {
        return applications.findAll().stream().map(ApplicationDtos.ApplicationResponse::from).toList();
    }

    public ApplicationDtos.ApplicationResponse create(ApplicationDtos.CreateRequest request) {
        if (applications.existsByNameIgnoreCase(request.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Application name already exists");
        }
        return ApplicationDtos.ApplicationResponse.from(
                applications.save(new ApplicationEntity(request.name(), request.ownerEmail())));
    }

    public List<ApplicationDtos.EnvironmentResponse> environments(UUID applicationId) {
        requireApplication(applicationId);
        return this.environments.findAllByApplicationIdOrderByName(applicationId).stream()
                .map(ApplicationDtos.EnvironmentResponse::from).toList();
    }

    public ApplicationDtos.EnvironmentResponse addEnvironment(
            UUID applicationId, ApplicationDtos.EnvironmentRequest request) {
        requireApplication(applicationId);
        if (environments.existsByApplicationIdAndNameIgnoreCase(applicationId, request.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Environment name already exists");
        }
        return ApplicationDtos.EnvironmentResponse.from(
                environments.save(new EnvironmentEntity(applicationId, request.name())));
    }

    private void requireApplication(UUID id) {
        if (!applications.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        }
    }
}
