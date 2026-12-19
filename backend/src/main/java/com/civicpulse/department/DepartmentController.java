package com.civicpulse.department;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ConflictException;
import com.civicpulse.common.ResourceNotFoundException;
import com.civicpulse.security.UserPrincipal;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public DepartmentController(DepartmentRepository departmentRepository,
                                UserRepository userRepository,
                                AuditService auditService) {
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public List<DepartmentResponse> listActiveDepartments() {
        return departmentRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<DepartmentResponse> createDepartment(@AuthenticationPrincipal UserPrincipal principal,
                                                               @Valid @RequestBody DepartmentRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (departmentRepository.findByCode(code).isPresent()) {
            throw new ConflictException("Department code already exists: " + code);
        }
        Department dept = new Department();
        dept.setCode(code);
        dept.setName(request.name().trim());
        dept.setDescription(request.description());
        dept.setActive(request.active() == null || request.active());
        Department saved = departmentRepository.save(dept);

        User actor = userRepository.findById(principal.getId()).orElse(null);
        auditService.log(actor, "DEPARTMENT_CREATED", "DEPARTMENT", String.valueOf(saved.getId()),
                "Created department " + code);
        return ResponseEntity.status(HttpStatus.CREATED).body(DepartmentResponse.from(saved));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public DepartmentResponse updateDepartment(@PathVariable Long id,
                                             @AuthenticationPrincipal UserPrincipal principal,
                                             @Valid @RequestBody DepartmentRequest request) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        dept.setName(request.name().trim());
        dept.setDescription(request.description());
        if (request.active() != null) {
            dept.setActive(request.active());
        }
        Department saved = departmentRepository.save(dept);
        User actor = userRepository.findById(principal.getId()).orElse(null);
        auditService.log(actor, "DEPARTMENT_UPDATED", "DEPARTMENT", String.valueOf(saved.getId()),
                "Updated department " + saved.getCode());
        return DepartmentResponse.from(saved);
    }
}
