package com.civicpulse.issue;

import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
public class AnalyticsController {
    private final EntityManager em;

    public AnalyticsController(EntityManager em) { this.em = em; }

    public record Row(String department, IssueStatus status, PriorityLevel priority,
                      Instant reportedAt, Instant deadline, Instant resolvedAt) {}
    public record Snapshot(Instant asOf, List<Row> rows) {}

    @GetMapping("/api/admin/analytics")
    @Transactional(readOnly = true)
    public Snapshot snapshot() {
        Instant now = Instant.now();
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        Instant start = now.atZone(zone).toLocalDate().minusDays(89).atStartOfDay(zone).toInstant();
        var rows = em.createQuery("""
                select d.name, i.status, i.priorityLevel, i.reportedAt, i.resolutionDeadline, i.resolvedAt
                from Issue i left join i.department d
                where i.synthetic = false and i.title not like :demo
                and i.reportedAt between :start and :now
                """, Object[].class)
            .setParameter("demo", "[SLA-DEMO]%")
            .setParameter("start", start).setParameter("now", now)
            .getResultList().stream()
            .map(r -> new Row(r[0] == null ? "Unassigned" : (String) r[0], (IssueStatus) r[1],
                    (PriorityLevel) r[2], (Instant) r[3], (Instant) r[4], (Instant) r[5]))
            .toList();
        return new Snapshot(now, rows);
    }
}
