package com.civicpulse.issue;

import com.civicpulse.security.UserPrincipal;
import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
public class NearbyController {
    private final EntityManager em;
    public NearbyController(EntityManager em) { this.em = em; }

    public record Pin(@NotNull @Positive Long categoryId,
                      @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
                      @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude) {}
    public record Result(boolean nearby, String ownTrackingId) {}

    @PostMapping("/api/issues/nearby")
    @PreAuthorize("hasRole('CITIZEN')")
    @Transactional(readOnly = true)
    public Result check(@Valid @RequestBody Pin pin, @AuthenticationPrincipal UserPrincipal me) {
        // A 0.001 degree latitude band covers 100 m even near the poles.
        BigDecimal band = new BigDecimal("0.001");
        var query = em.createQuery("""
                select i.latitude, i.longitude, i.reporter.id, i.trackingId
                from Issue i where i.category.id = :category and i.reporter is not null
                and i.synthetic = false and i.title not like :demo
                and i.status in :active and i.latitude between :south and :north
                and i.longitude is not null order by i.id desc
                """, Object[].class)
            .setParameter("category", pin.categoryId())
            .setParameter("demo", "[SLA-DEMO]%")
            .setParameter("active", List.of(IssueStatus.SUBMITTED, IssueStatus.VERIFIED,
                    IssueStatus.ASSIGNED, IssueStatus.IN_PROGRESS, IssueStatus.REOPENED))
            .setParameter("south", pin.latitude().subtract(band))
            .setParameter("north", pin.latitude().add(band));
        boolean nearby = false;
        try (var stream = query.getResultStream()) {
            var it = stream.iterator();
            while (it.hasNext()) {
                Object[] row = it.next();
                if (!NearbyDistance.matches(pin.latitude().doubleValue(), pin.longitude().doubleValue(),
                        ((Number)row[0]).doubleValue(), ((Number)row[1]).doubleValue())) continue;
                nearby = true;
                if (me.getId().equals(row[2])) return new Result(true, (String)row[3]);
            }
        }
        return new Result(nearby, null);
    }
}
