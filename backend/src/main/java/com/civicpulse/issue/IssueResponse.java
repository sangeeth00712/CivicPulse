package com.civicpulse.issue;

import java.math.BigDecimal;
import java.time.Instant;

public record IssueResponse(
        Long id,
        String trackingId,
        String title,
        String description,
        Long categoryId,
        String categoryCode,
        String categoryName,
        Long areaId,
        String areaName,
        BigDecimal latitude,
        BigDecimal longitude,
        String dataSourceCode,
        String dataSourceName,
        boolean synthetic,
        String reporterLabel,
        VerificationStatus verificationStatus,
        Integer severityScore,
        Integer urgencyScore,
        Integer impactScore,
        BigDecimal priorityScore,
        PriorityLevel priorityLevel,
        boolean priorityOverridden,
        Long departmentId,
        String departmentName,
        Long assignedWorkerId,
        String assignedWorkerName,
        IssueStatus status,
        int supportCount,
        Instant reportedAt,
        Instant verifiedAt,
        Instant resolutionDeadline,
        Instant resolvedAt,
        Instant closedAt, Long version, boolean hasReporter
) {
    public static IssueResponse from(Issue issue, boolean includeReporterName) {
        String label = includeReporterName ? issue.getReporterLabel() : null;
        if (includeReporterName && issue.getReporter() != null) {
            label = issue.getReporter().getFullName();
        } else if (label == null || label.isBlank()) {
            label = issue.getReporter() != null ? "Registered Citizen" : "Imported Record";
        }

        return new IssueResponse(
                issue.getId(),
                issue.getTrackingId(),
                issue.getTitle(),
                issue.getDescription(),
                issue.getCategory().getId(),
                issue.getCategory().getCode(),
                issue.getCategory().getName(),
                issue.getArea() != null ? issue.getArea().getId() : null,
                issue.getAreaName(),
                issue.getLatitude(),
                issue.getLongitude(),
                issue.getDataSource().getCode(),
                issue.getDataSource().getName(),
                issue.isSynthetic(),
                label,
                issue.getVerificationStatus(),
                issue.getSeverityScore(),
                issue.getUrgencyScore(),
                issue.getImpactScore(),
                issue.getPriorityScore(),
                issue.getPriorityLevel(),
                issue.isPriorityOverridden(),
                issue.getDepartment().getId(),
                issue.getDepartment().getName(),
                issue.getAssignedWorker() != null ? issue.getAssignedWorker().getId() : null,
                issue.getAssignedWorker() != null ? issue.getAssignedWorker().getFullName() : null,
                issue.getStatus(),
                issue.getSupportCount(),
                issue.getReportedAt(),
                issue.getVerifiedAt(),
                issue.getResolutionDeadline(),
                issue.getResolvedAt(),
                issue.getClosedAt(), issue.getVersion(), issue.getReporter() != null
        );
    }
}
