package com.civicpulse.evidence;

import java.time.Instant;

public record IssueImageResponse(
        Long id,
        Long issueId,
        ImageStage imageStage,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        Instant createdAt,
        String downloadUrl
) {
    public static IssueImageResponse from(IssueImage img) {
        return new IssueImageResponse(
                img.getId(),
                img.getIssue().getId(),
                img.getImageStage(),
                img.getOriginalFilename(),
                img.getContentType(),
                img.getFileSizeBytes(),
                img.getCreatedAt(),
                "/api/issues/" + img.getIssue().getId() + "/images/" + img.getId()
        );
    }
}
