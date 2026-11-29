package com.example.democyber.dto;

public record TokenResponse(String token, String type, long expiresInSeconds) {
}
