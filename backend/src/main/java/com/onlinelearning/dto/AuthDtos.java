package com.onlinelearning.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "First name is required")
            @Size(max = 50, message = "First name must be at most 50 characters")
            String firstName,
            @NotBlank(message = "Last name is required")
            @Size(max = 50, message = "Last name must be at most 50 characters")
            String lastName,
            @Email(message = "Please enter a valid email address")
            @NotBlank(message = "Email is required")
            @Size(max = 150, message = "Email must be at most 150 characters")
            String email,
            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
            String password
    ) {}

    public record LoginRequest(
            @Email(message = "Please enter a valid email address")
            @NotBlank(message = "Email is required")
            String email,
            @NotBlank(message = "Password is required")
            String password
    ) {}

    public record AuthResponse(
            String token,
            String role,
            Long userId,
            String email,
            String fullName,
            Long learnerId,
            Long instructorId
    ) {}

    public record UserProfileDto(
            Long userId,
            String email,
            String role,
            String fullName,
            Long learnerId,
            Long instructorId,
            String active
    ) {}
}
