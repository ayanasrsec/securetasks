package com.example.democyber.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TaskRequest(
        @NotBlank @Size(max = 100) String title,
        @Size(max = 1000) String description,
        // Boolean (not boolean): the field is optional, a missing value means "not set"
        Boolean done) {
}