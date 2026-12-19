package com.civicpulse.issue;

import com.civicpulse.department.Category;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IntakePriorityTest {
    private final IntakePriority rules = new IntakePriority(new BigDecimal("0.50"),
            new BigDecimal("0.30"), new BigDecimal("0.20"));
    private final Instant now = Instant.parse("2026-12-18T12:00:00Z");

    private Issue example(String code, String title, long days) {
        Issue issue = new Issue();
        Category category = new Category();
        category.setCode(code);
        issue.setCategory(category);
        issue.setTitle(title);
        issue.setDescription("Test report");
        issue.setReportedAt(now.minusSeconds(days * 86400));
        rules.apply(issue, now);
        return issue;
    }

    @Test void thresholds() {
        String[] scores = {"0","24.99","25","49.99","50","74.99","75","100"};
        PriorityLevel[] levels = {PriorityLevel.LOW, PriorityLevel.MEDIUM, PriorityLevel.HIGH, PriorityLevel.CRITICAL};
        for (int n=0; n<scores.length; n++)
            assertEquals(levels[n/2], IntakePriority.band(new BigDecimal(scores[n])));
    }

    @Test void demoReports() {
        assertEquals(new BigDecimal("22.00"), example("GARBAGE","Full bin",0).getPriorityScore());
        assertEquals(new BigDecimal("51.00"), example("POTHOLE","Pothole near college",0).getPriorityScore());
        assertEquals(new BigDecimal("83.00"), example("TRAFFIC_SIGNAL","Dark signal",0).getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, example("PUBLIC_PROPERTY","Live wire",0).getPriorityLevel());
    }

    @Test void ageAndOverride() {
        Issue item = example("GARBAGE","Full bin",7);
        assertEquals(new BigDecimal("28.00"), item.getPriorityScore());
        item.setPriorityOverridden(true);
        item.setPriorityLevel(PriorityLevel.HIGH);
        rules.apply(item, now);
        assertEquals(PriorityLevel.HIGH, item.getPriorityLevel());
    }
}
