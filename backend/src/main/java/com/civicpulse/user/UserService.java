package com.civicpulse.user;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.BadRequestException;
import com.civicpulse.common.ConflictException;
import com.civicpulse.common.ResourceNotFoundException;
import com.civicpulse.department.Department;
import com.civicpulse.department.DepartmentRepository;
import com.civicpulse.security.JwtService;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public UserService(UserRepository userRepository,
                       DepartmentRepository departmentRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findByIdWithDepartment(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return UserProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findByIdWithDepartment(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setFullName(request.fullName().trim());
        user.setPhone(trimToNull(request.phone()));
        User saved = userRepository.save(user);
        auditService.log(saved, "PROFILE_UPDATED", "USER", String.valueOf(saved.getId()),
                "Updated profile details");
        return UserProfileResponse.from(saved);
    }

    @Transactional
    public ResponseCookie changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must differ from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.incrementTokenVersion();
        User saved = userRepository.save(user);
        auditService.log(saved, "PASSWORD_CHANGED", "USER", String.valueOf(saved.getId()),
                "User changed password and rotated session token version");
        return jwtService.buildAuthCookie(jwtService.generateToken(saved));
    }

    @Transactional
    public UserProfileResponse createWorker(CreateWorkerRequest request, Long adminId) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }
        Department department = departmentRepository.findById(request.departmentId())
                .filter(Department::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Active department not found"));

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin actor not found"));

        User worker = new User();
        worker.setFullName(request.fullName().trim());
        worker.setEmail(normalizedEmail);
        worker.setPhone(trimToNull(request.phone()));
        worker.setPasswordHash(passwordEncoder.encode(request.password()));
        worker.setRole(Role.WORKER);
        worker.setDepartment(department);
        worker.setActive(true);

        User saved = userRepository.save(worker);
        auditService.log(admin, "WORKER_CREATED", "USER", String.valueOf(saved.getId()),
                "Provisioned worker for department " + department.getCode());
        return UserProfileResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> listWorkers(Long departmentId, Boolean active) {
        return userRepository.findWorkersFiltered(Role.WORKER, departmentId, active)
                .stream()
                .map(UserProfileResponse::from)
                .toList();
    }

    @Transactional
    public UserProfileResponse updateWorkerStatus(Long workerId, boolean active, Long adminId) {
        User worker = userRepository.findByIdWithDepartment(workerId)
                .orElseThrow(() -> new ResourceNotFoundException("Worker not found"));
        if (worker.getRole() != Role.WORKER) {
            throw new BadRequestException("Target account is not a maintenance worker");
        }
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin actor not found"));

        worker.setActive(active);
        if (!active) {
            worker.incrementTokenVersion();
        }
        User saved = userRepository.save(worker);
        auditService.log(admin, "WORKER_STATUS_UPDATED", "USER", String.valueOf(saved.getId()),
                "Set worker active=" + active);
        return UserProfileResponse.from(saved);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
