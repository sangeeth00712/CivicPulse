package com.civicpulse.auth;

import com.civicpulse.audit.AuditLogRepository;
import com.civicpulse.department.Department;
import com.civicpulse.department.DepartmentRepository;
import com.civicpulse.user.Role;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndUserIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Department roadsDepartment;

    @BeforeEach
    void setUp() {
        auditLogRepository.deleteAll();
        userRepository.deleteAll();
        roadsDepartment = departmentRepository.findByCode("ROADS_ENG").orElseThrow();
    }

    @Test
    void citizenRegistrationPreventsPrivilegeEscalationAndSetsHttpOnlyCookie() throws Exception {
        String payload = """
                {
                  "fullName": "Priya Nair",
                  "email": "priya@example.com",
                  "phone": "9876543210",
                  "password": "StrongPassword123",
                  "role": "ADMIN"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("priya@example.com"))
                .andExpect(jsonPath("$.role").value("CITIZEN"))
                .andReturn();

        Cookie authCookie = result.getResponse().getCookie("civicpulse_access");
        assertThat(authCookie).isNotNull();
        assertThat(authCookie.isHttpOnly()).isTrue();

        // Duplicate registration fails with 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict());

        // Citizen can fetch profile using the HttpOnly cookie
        mockMvc.perform(get("/api/users/profile").cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("priya@example.com"));

        // Citizen is forbidden from admin endpoints
        mockMvc.perform(get("/api/admin/workers").cookie(authCookie))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedProfileReturns401() throws Exception {
        mockMvc.perform(get("/api/users/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void logoutRevokesJwtTokenServerSide() throws Exception {
        createUser("citizen@example.com", "Password123!", Role.CITIZEN, null);

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("citizen@example.com", "Password123!"))))
                .andExpect(status().isOk())
                .andReturn();

        Cookie authCookie = loginResult.getResponse().getCookie("civicpulse_access");
        assertThat(authCookie).isNotNull();

        mockMvc.perform(post("/api/auth/logout").with(csrf()).cookie(authCookie))
                .andExpect(status().isNoContent());

        // Reusing the pre-logout JWT cookie must fail because tokenVersion incremented
        mockMvc.perform(get("/api/users/profile").cookie(authCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanProvisionAndDeactivateWorkerAndRevokeSession() throws Exception {
        createUser("admin@civicpulse.local", "AdminPass123!", Role.ADMIN, null);

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@civicpulse.local", "AdminPass123!"))))
                .andExpect(status().isOk())
                .andReturn();
        Cookie adminCookie = adminLogin.getResponse().getCookie("civicpulse_access");

        String workerJson = """
                {
                  "fullName": "Ravi Kumar",
                  "email": "ravi.worker@civicpulse.local",
                  "phone": "9000011111",
                  "departmentId": %d,
                  "password": "WorkerPass123!"
                }
                """.formatted(roadsDepartment.getId());

        MvcResult createWorkerRes = mockMvc.perform(post("/api/admin/workers")
                        .with(csrf())
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(workerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("WORKER"))
                .andExpect(jsonPath("$.departmentName").value("Roads and Engineering"))
                .andReturn();

        Long workerId = objectMapper.readTree(createWorkerRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult workerLogin = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("ravi.worker@civicpulse.local", "WorkerPass123!"))))
                .andExpect(status().isOk())
                .andReturn();
        Cookie workerCookie = workerLogin.getResponse().getCookie("civicpulse_access");

        mockMvc.perform(get("/api/users/profile").cookie(workerCookie))
                .andExpect(status().isOk());

        // Deactivate worker as admin
        mockMvc.perform(patch("/api/admin/workers/{id}/status", workerId)
                        .with(csrf())
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // Deactivated worker's token is rejected
        mockMvc.perform(get("/api/users/profile").cookie(workerCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginRateLimiterBlocksAfterTenFailures() throws Exception {
        createUser("ratelimit@example.com", "CorrectPass123!", Role.CITIZEN, null);
        String badBody = objectMapper.writeValueAsString(new LoginRequest("ratelimit@example.com", "WrongPass"));

        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(badBody))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void csrfEndpointProvidesTokenAndCookieForBrowserRegistration() throws Exception {
        MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();

        Cookie xsrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrfCookie).isNotNull();
        String token = objectMapper.readTree(csrfResult.getResponse().getContentAsString()).get("token").asText();
        assertThat(token).isNotBlank();

        String payload = """
                {
                  "fullName": "Sai Citizen",
                  "email": "sai.citizen@example.com",
                  "phone": "9876543210",
                  "password": "StrongPassword123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .cookie(xsrfCookie)
                        .header("X-XSRF-TOKEN", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("sai.citizen@example.com"));
    }

    private User createUser(String email, String rawPassword, Role role, Department department) {
        User u = new User();
        u.setFullName("Test User");
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setDepartment(department);
        u.setActive(true);
        return userRepository.save(u);
    }
}
