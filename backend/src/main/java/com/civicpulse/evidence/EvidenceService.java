package com.civicpulse.evidence;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.BadRequestException;
import com.civicpulse.common.ForbiddenException;
import com.civicpulse.common.ResourceNotFoundException;
import com.civicpulse.config.AppProperties;
import com.civicpulse.issue.Issue;
import com.civicpulse.issue.IssueRepository;
import com.civicpulse.issue.IssueService;
import com.civicpulse.security.UserPrincipal;
import com.civicpulse.user.Role;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
public class EvidenceService {

    private final IssueRepository issueRepository;
    private final IssueImageRepository issueImageRepository;
    private final UserRepository userRepository;
    private final IssueService issueService;
    private final StorageService storageService;
    private final AppProperties appProperties;
    private final AuditService auditService;

    public EvidenceService(IssueRepository issueRepository,
                           IssueImageRepository issueImageRepository,
                           UserRepository userRepository,
                           IssueService issueService,
                           StorageService storageService,
                           AppProperties appProperties,
                           AuditService auditService) {
        this.issueRepository = issueRepository;
        this.issueImageRepository = issueImageRepository;
        this.userRepository = userRepository;
        this.issueService = issueService;
        this.storageService = storageService;
        this.appProperties = appProperties;
        this.auditService = auditService;
    }

    public record LoadedEvidence(IssueImage metadata, Resource resource) {}

    @Transactional
    public IssueImageResponse uploadImage(Long issueId,
                                          MultipartFile file,
                                          ImageStage stage,
                                          UserPrincipal principal) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file to upload");
        }
        Issue issue = issueRepository.findByIdWithDetails(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));

        authorizeUpload(issue, stage, principal);

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded image file");
        }

        ImageSignatureValidator.ValidatedImage validated = ImageSignatureValidator.validate(
                bytes, appProperties.getStorage().getMaxFileSizeBytes());

        String safeOriginal = sanitizeOriginalName(file.getOriginalFilename(), validated.extension());
        String storedFilename = UUID.randomUUID() + validated.extension();

        storageService.store(issue.getId(), storedFilename, bytes);

        User uploader = userRepository.findById(principal.getId()).orElse(null);
        IssueImage image = new IssueImage();
        image.setIssue(issue);
        image.setUploadedBy(uploader);
        image.setImageStage(stage);
        image.setOriginalFilename(safeOriginal);
        image.setStoredFilename(storedFilename);
        image.setContentType(validated.contentType());
        image.setFileSizeBytes(bytes.length);
        image.setSha256Hash(validated.sha256Hex());

        IssueImage saved = issueImageRepository.save(image);
        auditService.log(uploader, "EVIDENCE_UPLOADED", "ISSUE", issue.getTrackingId(),
                "Uploaded " + stage + " evidence image " + storedFilename);
        return IssueImageResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<IssueImageResponse> listImages(Long issueId, UserPrincipal principal) {
        Issue issue = issueRepository.findByIdWithDetails(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));
        issueService.authorizeIssueView(issue, principal);
        return issueImageRepository.findByIssueIdOrderByCreatedAtAsc(issueId)
                .stream()
                .map(IssueImageResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public LoadedEvidence loadImage(Long issueId, Long imageId, UserPrincipal principal) {
        Issue issue = issueRepository.findByIdWithDetails(issueId)
                .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));
        issueService.authorizeIssueView(issue, principal);

        IssueImage image = issueImageRepository.findByIdAndIssueId(imageId, issueId)
                .orElseThrow(() -> new ResourceNotFoundException("Evidence image not found"));
        Resource resource = storageService.loadAsResource(issueId, image.getStoredFilename());
        return new LoadedEvidence(image, resource);
    }

    private void authorizeUpload(Issue issue, ImageStage stage, UserPrincipal principal) {
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        if (principal.getRole() == Role.CITIZEN) {
            boolean isOwner = issue.getReporter() != null && issue.getReporter().getId().equals(principal.getId());
            if (!isOwner || stage != ImageStage.REPORT) {
                throw new ForbiddenException("Citizens can only upload report evidence for their own issues");
            }
            return;
        }
        if (principal.getRole() == Role.WORKER) {
            boolean isAssigned = issue.getAssignedWorker() != null && issue.getAssignedWorker().getId().equals(principal.getId());
            if (!isAssigned || issue.getStatus() != com.civicpulse.issue.IssueStatus.IN_PROGRESS || stage != ImageStage.COMPLETION) {
                throw new ForbiddenException("Workers can only upload completion evidence for assigned tasks");
            }
            return;
        }
        throw new ForbiddenException("Unauthorized role for evidence upload");
    }

    private String sanitizeOriginalName(String rawName, String fallbackExt) {
        if (rawName == null || rawName.isBlank()) {
            return "evidence" + fallbackExt;
        }
        String baseName = Paths.get(rawName).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        return baseName.length() > 200 ? baseName.substring(0, 200) : baseName;
    }
}
