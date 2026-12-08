package com.distributedratelimiter.management.policy;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PolicyService {
    private final RateLimitPolicyRepository repository;

    public PolicyService(RateLimitPolicyRepository repository) {
        this.repository = repository;
    }

    public List<PolicyDtos.Response> list() {
        return repository.findAll().stream().map(PolicyDtos.Response::from).toList();
    }

    public PolicyDtos.Response get(UUID id) {
        return PolicyDtos.Response.from(find(id));
    }

    public PolicyDtos.Response create(PolicyDtos.CreateRequest request) {
        if (repository.existsByNameIgnoreCase(request.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Policy name already exists");
        }
        return PolicyDtos.Response.from(repository.save(new RateLimitPolicyEntity(
                request.name(), request.algorithm(), request.limit(), request.windowSeconds(),
                request.capacity(), request.refillRate(), request.leakRate())));
    }

    public PolicyDtos.Response update(UUID id, PolicyDtos.UpdateRequest request) {
        RateLimitPolicyEntity entity = find(id);
        entity.update(request.algorithm(), request.limit(), request.windowSeconds(),
                request.capacity(), request.refillRate(), request.leakRate());
        return PolicyDtos.Response.from(repository.save(entity));
    }

    public void archive(UUID id) {
        RateLimitPolicyEntity entity = find(id);
        entity.archive();
        repository.save(entity);
    }

    private RateLimitPolicyEntity find(UUID id) {
        return repository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Policy not found"));
    }
}
