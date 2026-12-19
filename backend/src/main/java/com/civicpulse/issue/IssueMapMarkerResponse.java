package com.civicpulse.issue;

import java.math.BigDecimal;
import java.time.Instant;

public record IssueMapMarkerResponse(
        Long id,
        String trackingId,
        String title,
        String categoryCode,
        String categoryName,
        String departmentName,
        String areaName,
        BigDecimal latitude,
        BigDecimal longitude,
        IssueStatus status,
        PriorityLevel priorityLevel,
        VerificationStatus verificationStatus,
        int supportCount,
        boolean synthetic,
        String dataSourceCode,
        Instant reportedAt
) {
    public static IssueMapMarkerResponse from(Issue issue) {
        return new IssueMapMarkerResponse(
                issue.getId(),
                issue.getTrackingId(),
                issue.getTitle(),
                issue.getCategory().getCode(),
                issue.getCategory().getName(),
                issue.getDepartment().getName(),
                issue.getAreaName(),
                issue.getLatitude(),
                issue.getLongitude(),
                issue.getStatus(),
                issue.getPriorityLevel(),
                issue.getVerificationStatus(),
                issue.getSupportCount(),
                issue.isSynthetic(),
                issue.getDataSource().getCode(),
                issue.getReportedAt()
        );
    }
}
