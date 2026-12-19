package com.civicpulse.issue;

import com.civicpulse.common.PageResponse;
import com.civicpulse.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/issues")
public class IssueController {

    private final IssueService issueService;

    public IssueController(IssueService issueService) {
        this.issueService = issueService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CITIZEN', 'ADMIN')")
    public ResponseEntity<IssueResponse> createIssue(@AuthenticationPrincipal UserPrincipal principal,
                                                     @Valid @RequestBody CreateIssueRequest request) {
        IssueResponse created = issueService.createCitizenIssue(request, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/my")
    public PageResponse<IssueResponse> listMyIssues(@AuthenticationPrincipal UserPrincipal principal,
                                                    @RequestParam(required = false) IssueStatus status,
                                                    @RequestParam(required = false) Long categoryId,
                                                    @RequestParam(required = false) String search,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return issueService.listMyIssues(principal.getId(), status, categoryId, search, page, size);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<IssueResponse> listAllIssues(@RequestParam(required = false) IssueStatus status,
                                                     @RequestParam(required = false) Long categoryId,
                                                     @RequestParam(required = false) Long departmentId,
                                                     @RequestParam(required = false) Long areaId,
                                                     @RequestParam(required = false) PriorityLevel priorityLevel,
                                                     @RequestParam(defaultValue = "false") boolean includeSynthetic,
                                                     @RequestParam(required = false) String search,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return issueService.listAdminIssues(status, categoryId, departmentId, areaId, priorityLevel,
                includeSynthetic, search, from, to, page, size);
    }

    @GetMapping("/map")
    @PreAuthorize("hasRole('ADMIN')")
    public List<IssueMapMarkerResponse> getMapMarkers(@RequestParam(defaultValue = "false") boolean includeSynthetic,
                                                      @RequestParam(required = false) Long categoryId,
                                                      @RequestParam(required = false) PriorityLevel priorityLevel,
                                                      @RequestParam(required = false) IssueStatus status,
                                                      @RequestParam(required = false) Long areaId,
                                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return issueService.getMapMarkers(includeSynthetic, categoryId, priorityLevel, status, areaId, from, to);
    }

    @GetMapping("/{id}")
    public IssueResponse getIssue(@PathVariable Long id,
                                  @AuthenticationPrincipal UserPrincipal principal) {
        return issueService.getIssueDetails(id, principal);
    }

    @GetMapping("/{id}/history")
    public List<IssueHistoryResponse> getIssueHistory(@PathVariable Long id,
                                                      @AuthenticationPrincipal UserPrincipal principal) {
        return issueService.getIssueHistory(id, principal);
    }
}
