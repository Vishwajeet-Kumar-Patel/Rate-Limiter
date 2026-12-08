package com.distributedratelimiter.management.application;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApiCredentialService {
    private final ApiCredentialRepository credentials;
    private final ApplicationRepository applications;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public ApiCredentialService(ApiCredentialRepository credentials,
                                ApplicationRepository applications,
                                PasswordEncoder passwordEncoder) {
        this.credentials = credentials;
        this.applications = applications;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<ApiCredentialDtos.CredentialResponse> list(UUID applicationId) {
        requireApplication(applicationId);
        return credentials.findAllByApplicationIdOrderByCreatedAtDesc(applicationId).stream()
                .map(ApiCredentialDtos.CredentialResponse::from).toList();
    }

    @Transactional
    public ApiCredentialDtos.CreatedResponse create(UUID applicationId, ApiCredentialDtos.CreateRequest request) {
        requireApplication(applicationId);
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String prefix = secret.substring(0, 8);
        ApiCredentialEntity entity = credentials.save(new ApiCredentialEntity(
                applicationId, request.name(), passwordEncoder.encode(secret), prefix));
        return new ApiCredentialDtos.CreatedResponse(
                entity.getId(), entity.getName(), entity.getKeyPrefix(), secret, entity.getCreatedAt());
    }

    @Transactional
    public void revoke(UUID applicationId, UUID credentialId) {
        requireApplication(applicationId);
        ApiCredentialEntity entity = credentials.findByIdAndApplicationId(credentialId, applicationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Credential not found"));
        entity.revoke();
        credentials.save(entity);
    }

    @Transactional(readOnly = true)
    public boolean matchesSecret(String secret) {
        if (secret == null || secret.length() < 8) {
            return false;
        }
        String prefix = secret.substring(0, 8);
        return credentials.findAllByKeyPrefixAndRevokedAtIsNull(prefix).stream()
                .anyMatch(credential -> passwordEncoder.matches(secret, credential.getSecretHash()));
    }

    private void requireApplication(UUID id) {
        if (!applications.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found");
        }
    }
}
