package com.civicpulse.issue;

import java.time.Instant;

public record IssueHistoryResponse(
        Long id,
        String previousStatus,
        String newStatus,
        String changedByName,
        String remarks,
        Instant changedAt
) {
    public static IssueHistoryResponse from(IssueHistory h) {
        return new IssueHistoryResponse(
                h.getId(),
                h.getPreviousStatus(),
                h.getNewStatus(),
                h.getChangedBy() != null ? h.getChangedBy().getFullName() : "System",
                h.getRemarks(),
                h.getChangedAt()
        );
    }
}
