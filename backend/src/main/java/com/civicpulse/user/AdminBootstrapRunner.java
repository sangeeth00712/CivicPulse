package com.civicpulse.user;

import com.civicpulse.audit.AuditService;
import com.civicpulse.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Provisions an initial administrator account from environment variables if no ADMIN exists yet.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;
    private final AuditService auditService;

    public AdminBootstrapRunner(UserRepository userRepository,
                                PasswordEncoder passwordEncoder,
                                AppProperties appProperties,
                                AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
        this.auditService = auditService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        String email = appProperties.getBootstrap().getAdminEmail();
        String password = appProperties.getBootstrap().getAdminPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()
                || "CHANGE_ME_ADMIN_PASSWORD".equals(password)) {
            log.info("No ADMIN account present and bootstrap password not configured; skipping admin bootstrap.");
            return;
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            return;
        }

        User admin = new User();
        admin.setFullName(appProperties.getBootstrap().getAdminName());
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);

        User saved = userRepository.save(admin);
        auditService.log(saved, "ADMIN_BOOTSTRAPPED", "USER", String.valueOf(saved.getId()),
                "Initial administrator account provisioned");
        log.info("Bootstrapped initial ADMIN account for {}", normalizedEmail);
    }
}
