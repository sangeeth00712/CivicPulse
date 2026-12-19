package com.civicpulse.issue;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.*;
import com.civicpulse.department.Area;
import com.civicpulse.department.AreaRepository;
import com.civicpulse.department.Category;
import com.civicpulse.department.CategoryRepository;
import com.civicpulse.ingestion.DataSource;
import com.civicpulse.ingestion.DataSourceRepository;
import com.civicpulse.security.UserPrincipal;
import com.civicpulse.user.Role;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class IssueService {

    private final IssueRepository issueRepository;
    private final IssueHistoryRepository issueHistoryRepository;
    private final CategoryRepository categoryRepository;
    private final AreaRepository areaRepository;
    private final DataSourceRepository dataSourceRepository;
    private final UserRepository userRepository;
    private final TrackingIdGenerator trackingIdGenerator;
    private final AuditService auditService;

    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    private final SlaService sla;
    public SlaPolicy deadlinePolicy() { return sla.policy(); }

    public IntakePriority intakePriority() {
        return jdbc.queryForObject(
                "SELECT severity_weight, urgency_weight, impact_weight FROM priority_config ORDER BY id DESC LIMIT 1",
                (rs, n) -> new IntakePriority(rs.getBigDecimal(1), rs.getBigDecimal(2), rs.getBigDecimal(3)));
    }

    public IssueService(IssueRepository issueRepository,
                        IssueHistoryRepository issueHistoryRepository,
                        CategoryRepository categoryRepository,
                        AreaRepository areaRepository,
                        DataSourceRepository dataSourceRepository,
                        UserRepository userRepository,
                        TrackingIdGenerator trackingIdGenerator,
                        AuditService auditService,
                        org.springframework.jdbc.core.JdbcTemplate jdbc, SlaService sla) {
        this.sla = sla;
        this.jdbc = jdbc;
        this.issueRepository = issueRepository;
        this.issueHistoryRepository = issueHistoryRepository;
        this.categoryRepository = categoryRepository;
        this.areaRepository = areaRepository;
        this.dataSourceRepository = dataSourceRepository;
        this.userRepository = userRepository;
        this.trackingIdGenerator = trackingIdGenerator;
        this.auditService = auditService;
    }

    @Transactional
    public IssueResponse createCitizenIssue(CreateIssueRequest request, Long reporterUserId) {
        GeoValidator.validateCoordinates(request.latitude(), request.longitude());

        Category category = categoryRepository.findByIdWithDepartment(request.categoryId())
                .filter(Category::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Active category not found"));

        User reporter = userRepository.findById(reporterUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Reporter user not found"));

        DataSource citizenSource = dataSourceRepository.findByCode("CITIZEN_PORTAL")
                .orElseThrow(() -> new IllegalStateException("CITIZEN_PORTAL data source missing"));

        Area area = resolveArea(request.areaId(), request.areaName());
        String areaName = area != null ? area.getName() : request.areaName().trim();

        Issue issue = new Issue();
        issue.setTrackingId(trackingIdGenerator.nextTrackingId());
        issue.setTitle(request.title().trim());
        issue.setDescription(request.description().trim());
        issue.setCategory(category);
        issue.setArea(area);
        issue.setAreaName(areaName);
        issue.setLatitude(request.latitude());
        issue.setLongitude(request.longitude());
        issue.setDataSource(citizenSource);
        issue.setReporter(reporter);
        issue.setReporterLabel(reporter.getFullName());
        issue.setVerificationStatus(VerificationStatus.PENDING);
        issue.setDepartment(category.getDefaultDepartment());
        issue.setStatus(IssueStatus.SUBMITTED);
        issue.setSynthetic(false);
        issue.setReportedAt(Instant.now());

        intakePriority().apply(issue, Instant.now());
        deadlinePolicy().assign(issue);
        Issue saved = issueRepository.save(issue);
        recordHistory(saved, null, IssueStatus.SUBMITTED.name(), reporter,
                "Submitted via CivicPulse portal; routed to " + category.getDefaultDepartment().getName());

        auditService.log(reporter, "ISSUE_CREATED", "ISSUE", saved.getTrackingId(),
                "Created issue in category " + category.getCode());
        return IssueResponse.from(saved, true);
    }

    @Transactional(readOnly = true)
    public PageResponse<IssueResponse> listMyIssues(Long userId,
                                                    IssueStatus status,
                                                    Long categoryId,
                                                    String search,
                                                    int page,
                                                    int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), clampSize(size), Sort.by(Sort.Direction.DESC, "reportedAt"));
        Page<Issue> results = issueRepository.findAll(
                IssueSpecifications.withFilters(userId, status, categoryId, null, null, null, true, search, null, null),
                pageable
        );
        return PageResponse.from(results.map(i -> IssueResponse.from(i, true)));
    }

    @Transactional(readOnly = true)
    public PageResponse<IssueResponse> listAdminIssues(IssueStatus status,
                                                       Long categoryId,
                                                       Long departmentId,
                                                       Long areaId,
                                                       PriorityLevel priorityLevel,
                                                       boolean includeSynthetic,
                                                       String search,
                                                       Instant from,
                                                       Instant to,
                                                       int page,
                                                       int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), clampSize(size), Sort.by(Sort.Direction.DESC, "reportedAt"));
        Page<Issue> results = issueRepository.findAll(
                IssueSpecifications.withFilters(null, status, categoryId, departmentId, areaId, priorityLevel,
                        includeSynthetic, search, from, to),
                pageable
        );
        return PageResponse.from(results.map(i -> IssueResponse.from(i, true)));
    }

    @Transactional(readOnly = true)
    public IssueResponse getIssueDetails(Long issueId, UserPrincipal principal) {
        Issue issue = issueRepository.findByIdWithDetails(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));
        authorizeIssueView(issue, principal);
        boolean includeReporter = principal.getRole() == Role.ADMIN
                || (issue.getReporter() != null && issue.getReporter().getId().equals(principal.getId()));
        return IssueResponse.from(issue, includeReporter);
    }

    @Transactional(readOnly = true)
    public List<IssueHistoryResponse> getIssueHistory(Long issueId, UserPrincipal principal) {
        Issue issue = issueRepository.findByIdWithDetails(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));
        authorizeIssueView(issue, principal);
        return issueHistoryRepository.findByIssueIdOrderByChangedAtAsc(issueId)
                .stream()
                .map(IssueHistoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<IssueMapMarkerResponse> getMapMarkers(boolean includeSynthetic,
                                                      Long categoryId,
                                                      PriorityLevel priorityLevel,
                                                      IssueStatus status,
                                                      Long areaId,
                                                      Instant from,
                                                      Instant to) {
        return issueRepository.findMapMarkers(includeSynthetic, categoryId, priorityLevel, status, areaId)
                .stream()
                .filter(i -> from == null || !i.getReportedAt().isBefore(from))
                .filter(i -> to == null || !i.getReportedAt().isAfter(to))
                .map(IssueMapMarkerResponse::from)
                .toList();
    }

    public void authorizeIssueView(Issue issue, UserPrincipal principal) {
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        if (principal.getRole() == Role.WORKER) {
            if (issue.getAssignedWorker() != null && issue.getAssignedWorker().getId().equals(principal.getId())) {
                return;
            }
            throw new ForbiddenException("Workers can only view tasks assigned to them");
        }
        boolean isOwner = issue.getReporter() != null && issue.getReporter().getId().equals(principal.getId());
        if (!isOwner) {
            throw new ForbiddenException("You do not have permission to view this issue");
        }
    }

    public void recordHistory(Issue issue, String previousStatus, String newStatus, User changedBy, String remarks) {
        IssueHistory history = new IssueHistory();
        history.setIssue(issue);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setChangedBy(changedBy);
        history.setRemarks(remarks);
        issueHistoryRepository.save(history);
        IssueNotifications.send(jdbc, issue, newStatus);
    }

    private Area resolveArea(Long areaId, String areaName) {
        if (areaId != null) {
            return areaRepository.findById(areaId)
                    .filter(Area::isActive)
                    .orElseThrow(() -> new ResourceNotFoundException("Active area not found"));
        }
        if (areaName != null && !areaName.isBlank()) {
            return areaRepository.findByNameIgnoreCase(areaName.trim()).orElse(null);
        }
        throw new BadRequestException("Either areaId or areaName must be provided");
    }

    private int clampSize(int size) {
        if (size <= 0) return 20;
        return Math.min(size, 100);
    }
}
