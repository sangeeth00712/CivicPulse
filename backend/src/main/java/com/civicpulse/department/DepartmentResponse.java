package com.civicpulse.department;

public record DepartmentResponse(
        Long id,
        String code,
        String name,
        String description,
        boolean active
) {
    public static DepartmentResponse from(Department d) {
        return new DepartmentResponse(d.getId(), d.getCode(), d.getName(), d.getDescription(), d.isActive());
    }
}
