package com.civicpulse.evidence;

import com.civicpulse.security.UserPrincipal;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/issues/{issueId}/images")
public class EvidenceController {

    private final EvidenceService evidenceService;

    public EvidenceController(EvidenceService evidenceService) {
        this.evidenceService = evidenceService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<IssueImageResponse> uploadImage(@PathVariable Long issueId,
                                                          @RequestParam("file") MultipartFile file,
                                                          @RequestParam(defaultValue = "REPORT") ImageStage stage,
                                                          @AuthenticationPrincipal UserPrincipal principal) {
        IssueImageResponse saved = evidenceService.uploadImage(issueId, file, stage, principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping
    public List<IssueImageResponse> listImages(@PathVariable Long issueId,
                                             @AuthenticationPrincipal UserPrincipal principal) {
        return evidenceService.listImages(issueId, principal);
    }

    @GetMapping("/{imageId}")
    public ResponseEntity<Resource> downloadImage(@PathVariable Long issueId,
                                                  @PathVariable Long imageId,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        EvidenceService.LoadedEvidence loaded = evidenceService.loadImage(issueId, imageId, principal);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.metadata().getContentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + loaded.metadata().getOriginalFilename() + "\"")
                .body(loaded.resource());
    }
}
