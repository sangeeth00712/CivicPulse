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
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository categoryRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public CategoryController(CategoryRepository categoryRepository,
                              DepartmentRepository departmentRepository,
                              UserRepository userRepository,
                              AuditService auditService) {
        this.categoryRepository = categoryRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public List<CategoryResponse> listActiveCategories() {
        return categoryRepository.findAllActiveWithDepartment()
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<CategoryResponse> createCategory(@AuthenticationPrincipal UserPrincipal principal,
                                                           @Valid @RequestBody CategoryRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.findByCodeWithDepartment(code).isPresent()) {
            throw new ConflictException("Category code already exists: " + code);
        }
        Department dept = departmentRepository.findById(request.defaultDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        Category cat = new Category();
        cat.setCode(code);
        cat.setName(request.name().trim());
        cat.setDescription(request.description());
        cat.setDefaultDepartment(dept);
        cat.setActive(request.active() == null || request.active());
        Category saved = categoryRepository.save(cat);

        User actor = userRepository.findById(principal.getId()).orElse(null);
        auditService.log(actor, "CATEGORY_CREATED", "CATEGORY", String.valueOf(saved.getId()),
                "Mapped " + code + " -> " + dept.getCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(CategoryResponse.from(saved));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CategoryResponse updateCategory(@PathVariable Long id,
                                           @AuthenticationPrincipal UserPrincipal principal,
                                           @Valid @RequestBody CategoryRequest request) {
        Category cat = categoryRepository.findByIdWithDepartment(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        Department dept = departmentRepository.findById(request.defaultDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        cat.setName(request.name().trim());
        cat.setDescription(request.description());
        cat.setDefaultDepartment(dept);
        if (request.active() != null) {
            cat.setActive(request.active());
        }
        Category saved = categoryRepository.save(cat);
        User actor = userRepository.findById(principal.getId()).orElse(null);
        auditService.log(actor, "CATEGORY_UPDATED", "CATEGORY", String.valueOf(saved.getId()),
                "Updated routing " + saved.getCode() + " -> " + dept.getCode());
        return CategoryResponse.from(saved);
    }
}
