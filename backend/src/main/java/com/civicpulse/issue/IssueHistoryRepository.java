package com.civicpulse.issue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IssueHistoryRepository extends JpaRepository<IssueHistory, Long> {

    @Query("SELECT h FROM IssueHistory h LEFT JOIN FETCH h.changedBy WHERE h.issue.id = :issueId ORDER BY h.changedAt ASC, h.id ASC")
    List<IssueHistory> findByIssueIdOrderByChangedAtAsc(@Param("issueId") Long issueId);
}
