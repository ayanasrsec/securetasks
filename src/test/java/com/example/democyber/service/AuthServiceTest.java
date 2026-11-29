package com.example.democyber.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.democyber.domain.AppUser;
import com.example.democyber.dto.LoginRequest;
import com.example.democyber.dto.RegisterRequest;
import com.example.democyber.dto.TokenResponse;
import com.example.democyber.repository.UserRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;

    @Mock
    private JwtService jwt;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, encoder, jwt, registry);
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(users.existsByUsername("alice")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.register(new RegisterRequest("alice", "S3cure-pass!")));

        assertEquals(409, ex.getStatusCode().value());
        verify(users, never()).save(any());
    }

    @Test
    void loginWithWrongPasswordIsRejectedAndCounted() {
        when(users.findByUsername("alice"))
                .thenReturn(Optional.of(new AppUser("alice", encoder.encode("correct-password"))));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("alice", "wrong-password")));

        assertEquals(401, ex.getStatusCode().value());
        assertEquals(1.0, registry.counter("login.failed").count());
    }

    @Test
    void loginWithUnknownUserGivesSameErrorAsWrongPassword() {
        when(users.findByUsername("ghost")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("ghost", "whatever-pass")));

        assertEquals(401, ex.getStatusCode().value());
        assertEquals("Invalid credentials", ex.getReason());
    }

    @Test
    void loginWithCorrectPasswordReturnsToken() {
        when(users.findByUsername("alice"))
                .thenReturn(Optional.of(new AppUser("alice", encoder.encode("correct-password"))));
        when(jwt.issue("alice")).thenReturn("fake.jwt.token");
        when(jwt.ttlSeconds()).thenReturn(3600L);

        TokenResponse response = service.login(new LoginRequest("alice", "correct-password"));

        assertEquals("fake.jwt.token", response.token());
        assertEquals(1.0, registry.counter("login.success").count());
    }
}
