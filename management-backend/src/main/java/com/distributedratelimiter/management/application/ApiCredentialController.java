package com.distributedratelimiter.management.application;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications/{applicationId}/credentials")
public class ApiCredentialController {
    private final ApiCredentialService service;

    public ApiCredentialController(ApiCredentialService service) {
        this.service = service;
    }

    @GetMapping
    public List<ApiCredentialDtos.CredentialResponse> list(@PathVariable UUID applicationId) {
        return service.list(applicationId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApiCredentialDtos.CreatedResponse create(
            @PathVariable UUID applicationId,
            @Valid @RequestBody ApiCredentialDtos.CreateRequest request) {
        return service.create(applicationId, request);
    }

    @PostMapping("/{credentialId}/revoke")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public void revoke(@PathVariable UUID applicationId, @PathVariable UUID credentialId) {
        service.revoke(applicationId, credentialId);
    }
}
