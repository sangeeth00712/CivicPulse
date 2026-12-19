package com.civicpulse.issue;

import com.civicpulse.user.User;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SlaPolicyTest {
    private final Instant start = Instant.parse("2026-12-18T12:00:00Z");
    private Issue report(PriorityLevel priority) {
        Issue issue = new Issue();
        issue.setPriorityLevel(priority);
        issue.setReportedAt(start);
        issue.setTitle("[SLA-DEMO] Traffic signal");
        issue.setReporter(new User());
        return issue;
    }

    @Test void normalHours() {
        int[] hours = {72,48,24,6};
        var policy = new SlaPolicy(72,48,24,6,false);
        for (PriorityLevel level : PriorityLevel.values()) {
            Issue issue = report(level);
            policy.assign(issue);
            assertEquals(start.plusSeconds(hours[level.ordinal()] * 3600L), issue.getResolutionDeadline());
        }
    }

    @Test void demoIsolation() {
        var policy = new SlaPolicy(72,48,24,6,true);
        Issue issue = report(PriorityLevel.LOW);
        policy.assign(issue);
        assertEquals(start.plusSeconds(60), issue.getResolutionDeadline());
        Issue regular = report(PriorityLevel.LOW);
        regular.setTitle("Public bench");
        policy.assign(regular);
        assertEquals(start.plusSeconds(72*3600), regular.getResolutionDeadline());
        Issue synthetic = report(PriorityLevel.HIGH);
        synthetic.setSynthetic(true);
        policy.assign(synthetic);
        assertNull(synthetic.getResolutionDeadline());
    }
}
