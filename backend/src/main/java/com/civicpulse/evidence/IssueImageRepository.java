package com.civicpulse.evidence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IssueImageRepository extends JpaRepository<IssueImage, Long> {
    List<IssueImage> findByIssueIdOrderByCreatedAtAsc(Long issueId);
    Optional<IssueImage> findByIdAndIssueId(Long id, Long issueId);
    boolean existsByIssueIdAndImageStage(Long issueId, ImageStage imageStage);
}
