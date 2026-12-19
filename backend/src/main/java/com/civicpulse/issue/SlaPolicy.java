package com.civicpulse.issue;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public record SlaPolicy(int low, int medium, int high, int critical, boolean demo) {
    public void assign(Issue issue) {
        if (issue.isSynthetic() || issue.getResolutionDeadline() != null) return;
        int hours = switch (issue.getPriorityLevel()) {
            case LOW -> low;
            case MEDIUM -> medium;
            case HIGH -> high;
            case CRITICAL -> critical;
        };
        if (hours <= 0) throw new IllegalStateException("SLA hours must be positive");
        Instant start = issue.getReportedAt();
        if (start == null) start = Instant.now();
        boolean shortDemo = demo && issue.getReporter() != null && issue.getTitle().startsWith("[SLA-DEMO]");
        issue.setResolutionDeadline(shortDemo ? start.plusSeconds(60) : start.plus(hours, ChronoUnit.HOURS));
    }
}
