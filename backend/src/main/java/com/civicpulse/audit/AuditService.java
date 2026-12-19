package com.civicpulse.audit;

import com.civicpulse.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records sanitized security and administrative audit events.
 */
@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(User actor, String actionType, String entityType, String entityId, String details) {
        AuditLog entry = new AuditLog();
        entry.setActor(actor);
        entry.setActorEmail(actor != null ? actor.getEmail() : "SYSTEM");
        entry.setActionType(actionType);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(sanitize(details));
        auditLogRepository.save(entry);
    }

    private String sanitize(String raw) {
        if (raw == null) {
            return null;
        }
        String cleaned = raw.replaceAll("[\\r\\n]+", " ").trim();
        return cleaned.length() > 1000 ? cleaned.substring(0, 1000) : cleaned;
    }
}
