package com.distributedratelimiter.management.application;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class ApiCredentialServiceTest {
    @Mock
    private ApiCredentialRepository credentials;
    @Mock
    private ApplicationRepository applications;
    private ApiCredentialService service;
    private BCryptPasswordEncoder encoder;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder();
        service = new ApiCredentialService(credentials, applications, encoder);
    }

    @Test
    void createsOneTimeSecretAndStoresOnlyItsHash() {
        UUID applicationId = UUID.randomUUID();
        when(applications.existsById(applicationId)).thenReturn(true);
        when(credentials.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(applicationId, new ApiCredentialDtos.CreateRequest("demo"));

        assertTrue(result.secret().length() >= 40);
        var captor = org.mockito.ArgumentCaptor.forClass(ApiCredentialEntity.class);
        verify(credentials).save(captor.capture());
        assertNotEquals(result.secret(), captor.getValue().getSecretHash());
        assertTrue(encoder.matches(result.secret(), captor.getValue().getSecretHash()));
        when(credentials.findAllByKeyPrefixAndRevokedAtIsNull(result.keyPrefix()))
                .thenReturn(java.util.List.of(captor.getValue()));
        assertTrue(service.matchesSecret(result.secret()));
    }
}
