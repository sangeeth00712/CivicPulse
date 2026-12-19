package com.civicpulse.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateWorkerRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Provide a valid email address")
        @Size(max = 180)
        String email,

        @Size(max = 30)
        String phone,

        @NotNull(message = "Department ID is required")
        Long departmentId,

        @NotBlank(message = "Initial password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password
) {}
