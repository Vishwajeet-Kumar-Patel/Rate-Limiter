package com.distributedratelimiter.management.application;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {
    @Mock
    private ApplicationRepository applications;
    @Mock
    private EnvironmentRepository environments;
    @InjectMocks
    private ApplicationService service;

    @Test
    void rejectsDuplicateApplications() {
        when(applications.existsByNameIgnoreCase("orders")).thenReturn(true);

        assertThrows(ResponseStatusException.class, () -> service.create(
                new ApplicationDtos.CreateRequest("orders", "owner@example.com")));
    }

    @Test
    void rejectsEnvironmentsForUnknownApplication() {
        UUID id = UUID.randomUUID();
        when(applications.existsById(id)).thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> service.addEnvironment(
                id, new ApplicationDtos.EnvironmentRequest("production")));
    }
}
