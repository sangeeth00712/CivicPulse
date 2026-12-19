package com.civicpulse.assignment;

import com.civicpulse.department.*;
import com.civicpulse.issue.*;
import com.civicpulse.security.UserPrincipal;
import com.civicpulse.user.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Base64;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="civicpulse.storage.local-dir=target/workflow-test")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class WorkflowIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired IssueService issues;
    @Autowired CategoryRepository categories;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate db;
    UserPrincipal admin, citizen, worker, stranger;
    IssueResponse issue;

    UserPrincipal account(String name, Role role, Department department) {
        User u = new User();
        u.setEmail(name + "@example.test");
        u.setFullName(name);
        u.setRole(role);
        u.setDepartment(department);
        u.setPasswordHash("disabled");
        return new UserPrincipal(users.saveAndFlush(u));
    }

    @BeforeEach void setup() {
        Category c = categories.findAllActiveWithDepartment().get(0);
        admin = account("reviewer", Role.ADMIN, null);
        citizen = account("owner", Role.CITIZEN, null);
        stranger = account("other", Role.CITIZEN, null);
        worker = account("repair", Role.WORKER, c.getDefaultDepartment());
        issue = issues.createCitizenIssue(new CreateIssueRequest("Road repair", "Surface damage near school",
                c.getId(), null, "Hanamkonda", new BigDecimal("18.00"), new BigDecimal("79.55")), citizen.getId());
    }

    void act(UserPrincipal who, String action, String expected) throws Exception {
        var req = multipart("/api/issues/{id}/workflow", issue.id());
        if (action.equals("RESOLVE")) {
            byte[] png = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=");
            req.file(new MockMultipartFile("file","repair.png","image/png",png));
        }
        mvc.perform(req.param("action", action).param("version", issue.version().toString())
                .param("workerId", worker.getId().toString()).param("note","Test update")
                .with(user(who)).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(expected));
        issue = issues.getIssueDetails(issue.id(), admin);
    }

    @Autowired SlaService sla;

    @Test void overdueOnceAndAdminOnly() throws Exception {
        var due = issue.resolutionDeadline();
        assertThat(due).isNotNull();
        sla.scanAt(due.minusSeconds(1));
        assertThat(sla.alerts()).noneMatch(a -> a.id() == issue.id());
        sla.scanAt(due.plusSeconds(1));
        sla.scanAt(due.plusSeconds(100));
        assertThat(db.queryForObject("SELECT COUNT(*) FROM escalations WHERE issue_id=?",
                Integer.class, issue.id())).isEqualTo(1);
        mvc.perform(get("/api/admin/escalations").with(user(admin))).andExpect(status().isOk());
        mvc.perform(get("/api/admin/escalations").with(user(citizen))).andExpect(status().isForbidden());
        assertThat(sla.alerts()).anyMatch(a -> a.id() == issue.id());
        act(admin,"REJECT","REJECTED");
        assertThat(sla.alerts()).noneMatch(a -> a.id() == issue.id());
    }

    @Test void resolvedComplaintIsExcluded() throws Exception {
        act(admin,"VERIFY","VERIFIED");
        act(admin,"ASSIGN","ASSIGNED");
        act(worker,"START","IN_PROGRESS");
        act(worker,"RESOLVE","RESOLVED");
        sla.scanAt(issue.resolutionDeadline().plusSeconds(60));
        assertThat(db.queryForObject("SELECT COUNT(*) FROM escalations WHERE issue_id=?",
                Integer.class, issue.id())).isZero();
    }

    @Test void repairAndReview() throws Exception {
        act(admin,"VERIFY","VERIFIED");
        act(admin,"ASSIGN","ASSIGNED");
        mvc.perform(get("/api/worker/tasks").with(user(worker))).andExpect(jsonPath("$[0].id").value(issue.id()));
        act(worker,"START","IN_PROGRESS");
        act(worker,"RESOLVE","RESOLVED");
        act(citizen,"REOPEN","REOPENED");
        act(admin,"ASSIGN","ASSIGNED");
        act(worker,"START","IN_PROGRESS");
        act(worker,"RESOLVE","RESOLVED");
        act(citizen,"CLOSE","CLOSED");
        assertThat(issues.getIssueHistory(issue.id(), citizen)).hasSize(10);
        assertThat(db.queryForObject("SELECT COUNT(*) FROM assignments WHERE issue_id=? AND status='COMPLETED'",
                Integer.class, issue.id())).isEqualTo(2);
    }

    @Test void denyInvalidActions() throws Exception {
        mvc.perform(get("/api/issues/{id}", issue.id()).with(user(stranger))).andExpect(status().isForbidden());
        mvc.perform(multipart("/api/issues/{id}/workflow",issue.id()).param("action","VERIFY")
                .param("version","0").with(user(citizen)).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(multipart("/api/issues/{id}/workflow",issue.id()).param("action","ASSIGN")
                .param("version","0").with(user(admin)).with(csrf())).andExpect(status().isConflict());
    }

    @Test void rejectWithExplanation() throws Exception {
        act(admin,"REJECT","REJECTED");
        assertThat(issue.verificationStatus()).isEqualTo(VerificationStatus.REJECTED);
    }

    @Test void inboxIsPrivateAndReadIsIdempotent() throws Exception {
        Long id = db.queryForObject("SELECT id FROM notifications WHERE issue_id=? AND user_id=?",
                Long.class, issue.id(), citizen.getId());
        mvc.perform(get("/api/notifications").with(user(stranger)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        mvc.perform(post("/api/notifications/{id}/read",id).with(user(stranger)).with(csrf()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/notifications").with(user(citizen)))
                .andExpect(jsonPath("$.unread").value(1)).andExpect(jsonPath("$.items[0].read").value(false));
        for (int n=0; n<2; n++)
            mvc.perform(post("/api/notifications/{id}/read",id).with(user(citizen)).with(csrf()))
                    .andExpect(status().isOk());
        mvc.perform(get("/api/notifications").with(user(citizen)))
                .andExpect(jsonPath("$.unread").value(0)).andExpect(jsonPath("$.items[0].read").value(true));
    }

    @Test void assignedWorkerAndAdminReceiveAlertsOnce() throws Exception {
        act(admin,"VERIFY","VERIFIED");
        act(admin,"ASSIGN","ASSIGNED");
        mvc.perform(get("/api/notifications").with(user(worker)))
                .andExpect(jsonPath("$.unread").value(1));
        sla.scanAt(issue.resolutionDeadline().plusSeconds(1));
        sla.scanAt(issue.resolutionDeadline().plusSeconds(60));
        for (var recipient : java.util.List.of(worker,admin))
            assertThat(db.queryForObject("SELECT COUNT(*) FROM notifications WHERE user_id=? AND issue_id=? AND type='OVERDUE'",
                    Integer.class,recipient.getId(),issue.id())).isEqualTo(1);
    }

    @Test void analyticsAccess() throws Exception {
        mvc.perform(get("/api/admin/analytics").with(user(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.rows").isNotEmpty())
            .andExpect(jsonPath("$.rows[0].title").doesNotExist());
        for (var who : new UserPrincipal[]{citizen, worker}) {
            mvc.perform(get("/api/admin/analytics").with(user(who))).andExpect(status().isForbidden());
        }
    }

    private org.springframework.test.web.servlet.ResultActions nearby(UserPrincipal who, String lat) throws Exception {
        return mvc.perform(post("/api/issues/nearby").with(user(who)).with(csrf())
            .contentType("application/json").content("""
                {"categoryId":%d,"latitude":%s,"longitude":79.55}
                """.formatted(issue.categoryId(), lat)));
    }

    @Test void nearbyReportRespectsOwnership() throws Exception {
        nearby(citizen, "18.0008").andExpect(status().isOk())
            .andExpect(jsonPath("$.ownTrackingId").value(issue.trackingId()));
        nearby(stranger, "18.0008").andExpect(status().isOk())
            .andExpect(jsonPath("$.nearby").value(true))
            .andExpect(jsonPath("$.ownTrackingId").doesNotExist())
            .andExpect(jsonPath("$.title").doesNotExist());
    }

    @Test void nearbyExcludesDistantAndRejectedReports() throws Exception {
        nearby(citizen, "18.001").andExpect(jsonPath("$.nearby").value(false));
        act(admin, "REJECT", "REJECTED");
        nearby(citizen, "18").andExpect(jsonPath("$.nearby").value(false));
    }

    @Test void nearbyValidatesPinAndRole() throws Exception {
        nearby(citizen, "91").andExpect(status().isBadRequest());
        nearby(worker, "18").andExpect(status().isForbidden());
    }

    @Autowired com.civicpulse.security.JwtService jwt;

    private jakarta.servlet.http.Cookie sessionFor(UserPrincipal who) {
        User account = users.findById(who.getId()).orElseThrow();
        var cookie = jwt.buildAuthCookie(jwt.generateToken(account));
        return new jakarta.servlet.http.Cookie(cookie.getName(), cookie.getValue());
    }

    @Test void currentSessionWorksAndRevokedSessionIsDenied() throws Exception {
        var session = sessionFor(citizen);
        mvc.perform(get("/api/notifications").cookie(session)).andExpect(status().isOk());
        User account = users.findById(citizen.getId()).orElseThrow();
        account.setTokenVersion(account.getTokenVersion() + 1);
        users.saveAndFlush(account);
        mvc.perform(get("/api/notifications").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test void roleChangeRequiresFreshLogin() throws Exception {
        var session = sessionFor(citizen);
        User account = users.findById(citizen.getId()).orElseThrow();
        account.setRole(Role.ADMIN);
        users.saveAndFlush(account);
        mvc.perform(get("/api/admin/analytics").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test void changedEmailInvalidatesPreviousSession() throws Exception {
        var session = sessionFor(citizen);
        User account = users.findById(citizen.getId()).orElseThrow();
        account.setEmail("renamed@example.test");
        users.saveAndFlush(account);
        mvc.perform(get("/api/notifications").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test void reusedEmailCannotInheritSession() throws Exception {
        var session = sessionFor(citizen);
        User account = users.findById(citizen.getId()).orElseThrow();
        account.setEmail("moved@example.test");
        users.saveAndFlush(account);
        account("owner", Role.CITIZEN, null);
        mvc.perform(get("/api/notifications").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test void notificationWritesRequireCsrf() throws Exception {
        mvc.perform(post("/api/notifications/1/read").cookie(sessionFor(citizen)))
            .andExpect(status().isForbidden());
    }

    @Test void restrictDocumentationAndManagementRoutes() throws Exception {
        for (String path : new String[]{"/v3/api-docs", "/swagger-ui/index.html", "/actuator/info"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).with(user(citizen))).andExpect(status().isForbidden());
        }
    }
}
