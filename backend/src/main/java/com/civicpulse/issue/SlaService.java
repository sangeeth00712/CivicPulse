package com.civicpulse.issue;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SlaService {
    private final JdbcTemplate db;
    private final EntityManager em;
    private final boolean demo;
    private static final String ACTIVE =
            "i.is_synthetic=false AND i.status IN ('SUBMITTED','VERIFIED','ASSIGNED','IN_PROGRESS','REOPENED')";

    public SlaService(JdbcTemplate db, EntityManager em,
                      @Value("${CIVICPULSE_SLA_DEMO:false}") boolean demo) {
        this.db = db;
        this.em = em;
        this.demo = demo;
    }

    public SlaPolicy policy() {
        return db.queryForObject("""
                SELECT low_sla_hours, medium_sla_hours, high_sla_hours, critical_sla_hours
                FROM priority_config ORDER BY id DESC LIMIT 1
                """, (rs,n) -> new SlaPolicy(rs.getInt(1),rs.getInt(2),rs.getInt(3),rs.getInt(4),demo));
    }

    @Scheduled(initialDelay=5000, fixedDelay=15000)
    @Transactional
    public void scan() {
        scanAt(Instant.now());
    }

    @Transactional
    public void scanAt(Instant now) {
        var config = policy();
        var policy = new SlaPolicy(config.low(),config.medium(),config.high(),config.critical(),false);
        // Use Hibernate's Instant mapping for deadline comparisons across time zones.
        List<Long> ids = em.createQuery("""
                select i.id from Issue i where i.synthetic = false and i.status in :states
                and (i.resolutionDeadline is null or i.resolutionDeadline <= :now) order by i.id
                """, Long.class)
                .setParameter("states", List.of(IssueStatus.SUBMITTED, IssueStatus.VERIFIED,
                        IssueStatus.ASSIGNED, IssueStatus.IN_PROGRESS, IssueStatus.REOPENED))
                .setParameter("now", now).getResultList();
        if (ids.isEmpty()) return;
        var seen = new java.util.HashSet<>(db.queryForList(
                "SELECT e.issue_id FROM escalations e JOIN issues i ON i.id=e.issue_id WHERE e.escalation_level=1 AND " + ACTIVE,
                Long.class));
        for (Long id : ids) {
            if (seen.contains(id)) continue;
            Issue issue = em.find(Issue.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (issue == null || issue.isSynthetic()) continue;
            switch (issue.getStatus()) {
                case CLOSED, RESOLVED, REJECTED -> { continue; }
                default -> { }
            }
            policy.assign(issue);
            var due = issue.getResolutionDeadline();
            if (now.isBefore(due)) continue;
            if (!db.queryForList("SELECT id FROM escalations WHERE issue_id=? AND escalation_level=1 FOR UPDATE",
                    Long.class, id).isEmpty()) continue;
            db.update("""
                    INSERT INTO escalations(issue_id, escalation_level, overdue_minutes, reason)
                    VALUES (?,1,?,?)
                    """, id, Duration.between(due, now).toMinutes(),
                    "Resolution deadline reached. Administrator review required.");
            IssueNotifications.send(db, issue, "OVERDUE");
        }
    }

    public record Alert(long id, String trackingId, String title, String department, String priority) {}

    @Transactional(readOnly=true)
    public List<Alert> alerts() {
        return db.query("""
                SELECT i.id, i.tracking_id, i.title, d.name, i.priority_level
                FROM escalations e JOIN issues i ON e.issue_id=i.id
                JOIN departments d ON i.department_id=d.id
                WHERE e.escalation_level=1 AND
                """ + ACTIVE + " ORDER BY i.resolution_deadline, i.id",
                (rs,n) -> new Alert(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5)));
    }
}
