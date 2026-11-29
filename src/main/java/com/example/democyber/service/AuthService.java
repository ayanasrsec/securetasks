package com.example.democyber.service;

import com.example.democyber.domain.AppUser;
import com.example.democyber.dto.LoginRequest;
import com.example.democyber.dto.RegisterRequest;
import com.example.democyber.dto.TokenResponse;
import com.example.democyber.repository.UserRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Counter loginFailed;
    private final Counter loginSuccess;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt, MeterRegistry registry) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        // Exposed to Prometheus as login_failed_total / login_success_total (Grafana alerts use these)
        this.loginFailed = Counter.builder("login.failed").description("Rejected login attempts").register(registry);
        this.loginSuccess = Counter.builder("login.success").description("Successful logins").register(registry);
    }

    public void register(RegisterRequest request) {
        if (users.existsByUsername(request.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }
        users.save(new AppUser(request.username(), encoder.encode(request.password())));
    }

    public TokenResponse login(LoginRequest request) {
        Optional<AppUser> user = users.findByUsername(request.username());
        // Same error for "unknown user" and "wrong password" so attackers learn nothing
        if (user.isEmpty() || !encoder.matches(request.password(), user.get().getPasswordHash())) {
            loginFailed.increment();
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        loginSuccess.increment();
        return new TokenResponse(jwt.issue(user.get().getUsername()), "Bearer", jwt.ttlSeconds());
    }
}
