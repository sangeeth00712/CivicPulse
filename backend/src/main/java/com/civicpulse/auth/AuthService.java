package com.civicpulse.auth;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.ConflictException;
import com.civicpulse.common.TooManyRequestsException;
import com.civicpulse.security.JwtService;
import com.civicpulse.security.LoginRateLimiter;
import com.civicpulse.security.UserPrincipal;
import com.civicpulse.user.Role;
import com.civicpulse.user.User;
import com.civicpulse.user.UserProfileResponse;
import com.civicpulse.user.UserRepository;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LoginRateLimiter loginRateLimiter;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       LoginRateLimiter loginRateLimiter,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.loginRateLimiter = loginRateLimiter;
        this.auditService = auditService;
    }

    public record AuthResult(UserProfileResponse profile, ResponseCookie cookie) {}

    @Transactional
    public AuthResult registerCitizen(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User citizen = new User();
        citizen.setFullName(request.fullName().trim());
        citizen.setEmail(normalizedEmail);
        citizen.setPhone(trimToNull(request.phone()));
        citizen.setPasswordHash(passwordEncoder.encode(request.password()));
        citizen.setRole(Role.CITIZEN);
        citizen.setActive(true);

        User saved = userRepository.save(citizen);
        auditService.log(saved, "CITIZEN_REGISTERED", "USER", String.valueOf(saved.getId()),
                "Self-registered citizen account");

        String token = jwtService.generateToken(saved);
        return new AuthResult(UserProfileResponse.from(saved), jwtService.buildAuthCookie(token));
    }

    @Transactional
    public AuthResult login(LoginRequest request, String clientIp) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        String rateKey = (clientIp != null ? clientIp : "unknown") + "|" + normalizedEmail;

        if (loginRateLimiter.isBlocked(rateKey)) {
            throw new TooManyRequestsException("Too many failed login attempts. Please try again in 5 minutes.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
            );
        } catch (AuthenticationException ex) {
            loginRateLimiter.recordFailure(rateKey);
            throw new BadCredentialsException("Invalid email or password");
        }

        User user = userRepository.findByEmailWithDepartment(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (!user.isActive()) {
            loginRateLimiter.recordFailure(rateKey);
            throw new BadCredentialsException("Invalid email or password");
        }

        loginRateLimiter.clear(rateKey);
        auditService.log(user, "USER_LOGIN", "USER", String.valueOf(user.getId()),
                "Authenticated session issued for role " + user.getRole());

        String token = jwtService.generateToken(user);
        return new AuthResult(UserProfileResponse.from(user), jwtService.buildAuthCookie(token));
    }

    @Transactional
    public ResponseCookie logout(UserPrincipal principal) {
        if (principal != null) {
            userRepository.findById(principal.getId()).ifPresent(user -> {
                user.incrementTokenVersion();
                userRepository.save(user);
                auditService.log(user, "USER_LOGOUT", "USER", String.valueOf(user.getId()),
                        "Session token revoked");
            });
        }
        return jwtService.buildLogoutCookie();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
