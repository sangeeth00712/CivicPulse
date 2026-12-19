package com.civicpulse.issue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IssueRepository extends JpaRepository<Issue, Long>, JpaSpecificationExecutor<Issue> {

    @Query("""
            SELECT i FROM Issue i
            JOIN FETCH i.category
            JOIN FETCH i.department
            JOIN FETCH i.dataSource
            LEFT JOIN FETCH i.area
            LEFT JOIN FETCH i.reporter
            LEFT JOIN FETCH i.assignedWorker
            WHERE i.id = :id
            """)
    Optional<Issue> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT i FROM Issue i
            JOIN FETCH i.category
            JOIN FETCH i.department
            JOIN FETCH i.dataSource
            WHERE (:includeSynthetic = true OR i.synthetic = false)
              AND (:categoryId IS NULL OR i.category.id = :categoryId)
              AND (:priorityLevel IS NULL OR i.priorityLevel = :priorityLevel)
              AND (:status IS NULL OR i.status = :status)
              AND (:areaId IS NULL OR i.area.id = :areaId)
            ORDER BY i.reportedAt DESC
            """)
    List<Issue> findMapMarkers(@Param("includeSynthetic") boolean includeSynthetic,
                               @Param("categoryId") Long categoryId,
                               @Param("priorityLevel") PriorityLevel priorityLevel,
                               @Param("status") IssueStatus status,
                               @Param("areaId") Long areaId);
}
