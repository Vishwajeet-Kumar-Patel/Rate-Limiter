package com.distributedratelimiter.management.auth;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private UserRepository repository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private AuthService service;

    @Test
    void rejectsShortPasswords() {
        when(repository.existsByEmailIgnoreCase("user@example.com")).thenReturn(false);
        var request = new AuthDtos.RegisterRequest("user@example.com", "short");

        assertThrows(ResponseStatusException.class, () -> service.register(request));
    }
}
