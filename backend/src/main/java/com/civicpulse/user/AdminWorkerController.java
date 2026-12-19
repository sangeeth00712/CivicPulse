package com.civicpulse.user;

import com.civicpulse.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/workers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminWorkerController {

    private final UserService userService;

    public AdminWorkerController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<UserProfileResponse> createWorker(@AuthenticationPrincipal UserPrincipal principal,
                                                            @Valid @RequestBody CreateWorkerRequest request) {
        UserProfileResponse created = userService.createWorker(request, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<UserProfileResponse> listWorkers(@RequestParam(required = false) Long departmentId,
                                                 @RequestParam(required = false) Boolean active) {
        return userService.listWorkers(departmentId, active);
    }

    @PatchMapping("/{id}/status")
    public UserProfileResponse updateWorkerStatus(@PathVariable Long id,
                                                    @AuthenticationPrincipal UserPrincipal principal,
                                                    @Valid @RequestBody UpdateWorkerStatusRequest request) {
        return userService.updateWorkerStatus(id, request.active(), principal.getId());
    }
}
