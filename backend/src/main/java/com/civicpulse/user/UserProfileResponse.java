package com.civicpulse.user;

import java.time.Instant;

public record UserProfileResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        Role role,
        Long departmentId,
        String departmentName,
        boolean active,
        Instant createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getDepartment() != null ? user.getDepartment().getId() : null,
                user.getDepartment() != null ? user.getDepartment().getName() : null,
                user.isActive(),
                user.getCreatedAt()
        );
    }
}
