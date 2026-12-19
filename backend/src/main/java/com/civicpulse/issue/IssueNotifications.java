package com.civicpulse.issue;

import org.springframework.jdbc.core.JdbcTemplate;

// Run on the caller's transaction so rejected or rolled back events leave no alerts.
final class IssueNotifications {
    private IssueNotifications() {}

    static void send(JdbcTemplate db, Issue issue, String event) {
        if (issue.isSynthetic()) return;
        var reporter = issue.getReporter();
        if ("SUBMITTED".equals(event) && reporter == null) return;
        String text = switch (event) {
            case "SUBMITTED" -> "Complaint submitted";
            case "VERIFIED" -> "Report verified";
            case "REJECTED" -> "Report rejected. See the timeline for details";
            case "ASSIGNED" -> "Repair assigned";
            case "IN_PROGRESS" -> "Repair started";
            case "RESOLVED" -> "Repair submitted for review";
            case "REOPENED" -> "Another repair requested";
            case "CLOSED" -> "Complaint closed";
            case "OVERDUE" -> "Resolution deadline passed";
            default -> null;
        };
        if (text == null) return;
        String title = issue.getTrackingId() + " · " + text;
        if (reporter != null && !"OVERDUE".equals(event)) {
            notifyUser(db, issue, reporter.getId(), event, title);
        }
        if (issue.getAssignedWorker() != null && ("ASSIGNED".equals(event) || "OVERDUE".equals(event))) {
            notifyUser(db, issue, issue.getAssignedWorker().getId(), event, title);
        }
        switch (event) {
            case "SUBMITTED", "REOPENED", "OVERDUE", "RESOLVED", "CLOSED" ->
                db.update("""
                    INSERT INTO notifications(user_id,issue_id,type,title,message)
                    SELECT id,?,?,?,? FROM users WHERE role='ADMIN' AND active=true
                    """, issue.getId(), event, title, issue.getTitle());
            default -> { }
        }
    }

    private static void notifyUser(JdbcTemplate db, Issue issue, Long user, String event, String title) {
        db.update("INSERT INTO notifications(user_id,issue_id,type,title,message) VALUES (?,?,?,?,?)",
                user, issue.getId(), event, title, issue.getTitle());
    }
}
