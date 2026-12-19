package com.civicpulse.issue;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SlaController {
    private final SlaService sla;
    public SlaController(SlaService sla) { this.sla = sla; }

    @GetMapping("/api/admin/escalations")
    public List<SlaService.Alert> alerts() { return sla.alerts(); }
}
