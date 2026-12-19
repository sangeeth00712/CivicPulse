package com.civicpulse.ingestion;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ImportBatchRepository extends JpaRepository<ImportBatch, Long> {
    boolean existsByFileSha256(String fileSha256);

    @Query("SELECT b FROM ImportBatch b JOIN FETCH b.dataSource JOIN FETCH b.uploadedBy ORDER BY b.createdAt DESC")
    List<ImportBatch> findAllOrderByCreatedAtDesc();
}
