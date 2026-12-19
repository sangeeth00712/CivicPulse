package com.civicpulse.assignment;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.*;
import com.civicpulse.evidence.*;
import com.civicpulse.issue.*;
import com.civicpulse.security.UserPrincipal;
import com.civicpulse.user.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.time.Instant;
import java.util.List;
import static com.civicpulse.issue.IssueStatus.*;

@Service
public class WorkflowService {
    private final EntityManager em;
    private final JdbcTemplate db;
    private final IssueService issues;
    private final EvidenceService evidence;
    private final AuditService audit;

    public WorkflowService(EntityManager em, JdbcTemplate db, IssueService issues,
                           EvidenceService evidence, AuditService audit) {
        this.em = em;
        this.db = db;
        this.issues = issues;
        this.evidence = evidence;
        this.audit = audit;
    }

    @Transactional(readOnly=true)
    public List<IssueResponse> tasks(UserPrincipal principal) {
        require(principal.getRole() == Role.WORKER);
        return em.createQuery("select i from Issue i where i.assignedWorker.id = :uid "
                + "and i.status in :states order by i.reportedAt", Issue.class)
                .setParameter("uid", principal.getId())
                .setParameter("states", List.of(ASSIGNED, IN_PROGRESS))
                .getResultList().stream().map(i -> IssueResponse.from(i, false)).toList();
    }

    @Transactional
    public IssueResponse change(Long id, String action, Long version, Long workerId,
                                String note, MultipartFile file, UserPrincipal principal) {
        Issue issue = em.find(Issue.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (issue == null) throw new ResourceNotFoundException("Issue not found");
        issues.authorizeIssueView(issue, principal);
        User actor = em.find(User.class, principal.getId());
        require(actor != null && actor.isActive() && actor.getRole() == principal.getRole());
        if (!issue.getVersion().equals(version)) throw new ConflictException("Issue changed. Refresh and retry.");
        if (issue.isSynthetic()) throw new BadRequestException("Synthetic reports are read-only.");
        IssueStatus old = issue.getStatus();
        Role role = actor.getRole();
        Instant now = Instant.now();
        String text = note.strip();
        if (text.length() > 500) throw new BadRequestException("Use at most 500 characters.");
        if (List.of("REJECT","RESOLVE","REOPEN").contains(action) && text.isBlank())
            throw new BadRequestException("Enter a reason or repair summary.");

        switch (action) {
            case "VERIFY", "REJECT" -> {
                require(role == Role.ADMIN);
                check(old == SUBMITTED);
                boolean valid = action.equals("VERIFY");
                issue.setVerificationStatus(valid ? VerificationStatus.VERIFIED : VerificationStatus.REJECTED);
                if (valid) issue.setVerifiedAt(now);
                issue.setStatus(valid ? VERIFIED : REJECTED);
            }
            case "ASSIGN" -> {
                require(role == Role.ADMIN);
                check(old == VERIFIED || old == REOPENED);
                User worker = workerId == null ? null : em.find(User.class, workerId, LockModeType.PESSIMISTIC_READ);
                if (worker == null || !worker.isActive() || worker.getRole() != Role.WORKER
                        || worker.getDepartment() == null
                        || !worker.getDepartment().getId().equals(issue.getDepartment().getId()))
                    throw new BadRequestException("Select an active worker in the issue department.");
                db.update("INSERT INTO assignments (issue_id,worker_id,assigned_by,department_id,notes) VALUES (?,?,?,?,?)",
                        id, workerId, actor.getId(), issue.getDepartment().getId(), text);
                issue.setAssignedWorker(worker);
                issue.setStatus(ASSIGNED);
                text = "Assigned to " + worker.getFullName() + ". " + text;
            }
            case "START" -> {
                require(role == Role.WORKER);
                check(old == ASSIGNED);
                issue.setStatus(IN_PROGRESS);
            }
            case "RESOLVE" -> {
                require(role == Role.WORKER);
                check(old == IN_PROGRESS);
                if (file == null || file.isEmpty()) throw new BadRequestException("Attach a completion photo.");
                check(db.update("UPDATE assignments SET status='COMPLETED', completed_at=CURRENT_TIMESTAMP, "
                        + "version=version+1 WHERE issue_id=? AND worker_id=? AND status='ACTIVE'",
                        id, actor.getId()) == 1);
                evidence.uploadImage(id, file, ImageStage.COMPLETION, principal);
                issue.setResolvedAt(now);
                issue.setStatus(RESOLVED);
            }
            case "CLOSE", "REOPEN" -> {
                require(role == Role.CITIZEN || (role == Role.ADMIN && issue.getReporter() == null));
                check(old == RESOLVED);
                if (action.equals("CLOSE")) {
                    issue.setClosedAt(now);
                    issue.setStatus(CLOSED);
                } else {
                    issue.setAssignedWorker(null);
                    issue.setResolvedAt(null);
                    issue.setStatus(REOPENED);
                }
            }
            default -> throw new BadRequestException("Unknown action");
        }
        issues.recordHistory(issue, old.name(), issue.getStatus().name(), actor, text);
        audit.log(actor, "ISSUE_" + action, "ISSUE", issue.getTrackingId(), old + " -> " + issue.getStatus());
        em.flush();
        return IssueResponse.from(issue, role != Role.WORKER);
    }

    private static void check(boolean valid) {
        if (!valid) throw new ConflictException("This action is unavailable. Refresh the issue.");
    }

    private static void require(boolean allowed) {
        if (!allowed) throw new ForbiddenException("This action is restricted.");
    }
}
