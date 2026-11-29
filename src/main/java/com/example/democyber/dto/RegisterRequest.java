package com.example.democyber.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(min = 3, max = 50)
        @Pattern(regexp = "^[a-zA-Z0-9_.-]+$", message = "only letters, digits, '_', '.' and '-' are allowed")
        String username,
        // BCrypt only uses the first 72 bytes, so longer passwords are refused
        @NotBlank @Size(min = 8, max = 72) String password) {
}
