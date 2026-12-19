package com.civicpulse.department;

public record CategoryResponse(
        Long id,
        String code,
        String name,
        String description,
        Long defaultDepartmentId,
        String defaultDepartmentName,
        boolean active
) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(
                c.getId(),
                c.getCode(),
                c.getName(),
                c.getDescription(),
                c.getDefaultDepartment().getId(),
                c.getDefaultDepartment().getName(),
                c.isActive()
        );
    }
}
