package com.civicpulse.issue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Pattern;

/** Prototype intake estimates. Human verification remains mandatory. */
public record IntakePriority(BigDecimal severity, BigDecimal urgency, BigDecimal impact) {
    private static final Pattern HAZARD = Pattern.compile(
            "\\b(live wire|exposed wires?|open manhole|road collapse|sinkhole|electric shock)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern BUSY_SITE = Pattern.compile(
            "\\b(school|hospital|college|market|bus stand|railway station)\\b",
            Pattern.CASE_INSENSITIVE);

    public IntakePriority {
        if (severity.signum() < 0 || urgency.signum() < 0 || impact.signum() < 0 ||
                severity.add(urgency).add(impact).compareTo(BigDecimal.ONE) != 0) {
            throw new IllegalStateException("Priority weights must be nonnegative and sum to 1");
        }
    }

    static PriorityLevel band(BigDecimal score) {
        if (score.compareTo(BigDecimal.valueOf(75)) >= 0) return PriorityLevel.CRITICAL;
        if (score.compareTo(BigDecimal.valueOf(50)) >= 0) return PriorityLevel.HIGH;
        if (score.compareTo(BigDecimal.valueOf(25)) >= 0) return PriorityLevel.MEDIUM;
        return PriorityLevel.LOW;
    }

    public void apply(Issue issue, Instant now) {
        if (issue.isPriorityOverridden()) return;
        // Each category supplies baseline severity, urgency and impact out of 100.
        int[] base = switch (issue.getCategory().getCode()) {
            case "TRAFFIC_SIGNAL" -> new int[]{80, 90, 80};
            case "DRAINAGE" -> new int[]{60, 60, 60};
            case "WATER_LEAKAGE" -> new int[]{50, 60, 50};
            case "ROAD_DAMAGE" -> new int[]{50, 40, 60};
            case "POTHOLE" -> new int[]{50, 40, 40};
            case "STREETLIGHT" -> new int[]{35, 40, 35};
            case "FOOTPATH_DAMAGE" -> new int[]{35, 30, 40};
            case "GARBAGE" -> new int[]{20, 20, 30};
            case "PUBLIC_PROPERTY" -> new int[]{25, 25, 25};
            default -> new int[]{40, 40, 40};
        };
        String text = issue.getTitle() + " " + issue.getDescription();
        boolean hazard = HAZARD.matcher(text).find();
        long hours = issue.getReportedAt() == null ? 0 :
                Math.max(0, Duration.between(issue.getReportedAt(), now).toHours());
        int s = hazard ? 100 : base[0];
        int u = hazard ? 100 : Math.min(100, base[1] + (int)Math.min(20, hours / 24 * 5));
        int i = Math.min(100, base[2] + (BUSY_SITE.matcher(text).find() ? 30 : 0));
        BigDecimal score = severity.multiply(BigDecimal.valueOf(s))
                .add(urgency.multiply(BigDecimal.valueOf(u)))
                .add(impact.multiply(BigDecimal.valueOf(i))).setScale(2, RoundingMode.HALF_UP);
        issue.setSeverityScore(s);
        issue.setUrgencyScore(u);
        issue.setImpactScore(i);
        issue.setPriorityScore(score);
        issue.setPriorityLevel(band(score));
    }
}
