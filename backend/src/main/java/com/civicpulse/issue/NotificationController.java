package com.civicpulse.issue;

import com.civicpulse.security.UserPrincipal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final JdbcTemplate db;

    // DATETIME defaults to the database session's wall clock.
    private final ZoneId databaseZone;

    public NotificationController(JdbcTemplate db,
            @Value("${civicpulse.notifications.zone:}") String zone) {
        this.db = db;
        this.databaseZone = zone.isBlank() ? ZoneId.systemDefault() : ZoneId.of(zone);
    }

    public record Item(long id, String title, String message, boolean read, Instant createdAt) {}
    public record Inbox(long unread, List<Item> items) {}

    @GetMapping
    @Transactional(readOnly=true)
    public Inbox inbox(@AuthenticationPrincipal UserPrincipal me) {
        long count = db.queryForObject("SELECT COUNT(*) FROM notifications WHERE user_id=? AND is_read=false",
                Long.class, me.getId());
        var items = db.query("""
                SELECT id,title,message,is_read,created_at FROM notifications
                WHERE user_id=? ORDER BY is_read ASC,id DESC LIMIT 30
                """, (rs,n) -> new Item(rs.getLong(1),rs.getString(2),rs.getString(3),
                        rs.getBoolean(4),rs.getObject(5, LocalDateTime.class).atZone(databaseZone).toInstant()), me.getId());
        return new Inbox(count, items);
    }

    @PostMapping("/{id}/read")
    @Transactional
    public void markRead(@AuthenticationPrincipal UserPrincipal me, @PathVariable("id") long id) {
        db.update("""
                UPDATE notifications SET is_read=true,read_at=CURRENT_TIMESTAMP
                WHERE user_id=? AND id=? AND is_read=false
                """, me.getId(), id);
    }
}
