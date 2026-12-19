package com.civicpulse.assignment;

import com.civicpulse.issue.IssueResponse;
import com.civicpulse.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/api")
public class WorkflowController {
    private final WorkflowService service;

    public WorkflowController(WorkflowService service) {
        this.service = service;
    }

    @GetMapping("/worker/tasks")
    public List<IssueResponse> tasks(@AuthenticationPrincipal UserPrincipal user) {
        return service.tasks(user);
    }

    @PostMapping(value="/issues/{id}/workflow", consumes="multipart/form-data")
    public IssueResponse change(@PathVariable Long id, @RequestParam String action,
            @RequestParam Long version, @RequestParam(required=false) Long workerId,
            @RequestParam(defaultValue="") String note,
            @RequestParam(required=false) MultipartFile file,
            @AuthenticationPrincipal UserPrincipal user) {
        return service.change(id, action, version, workerId, note, file, user);
    }
}
