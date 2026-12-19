package com.civicpulse.ingestion;

import java.time.Instant;

public record ImportBatchResponse(
        Long id,
        String dataSourceCode,
        String dataSourceName,
        boolean synthetic,
        String uploadedByEmail,
        String fileName,
        int totalRows,
        int insertedRows,
        int skippedRows,
        int failedRows,
        String status,
        String errorSummary,
        Instant createdAt
) {
    public static ImportBatchResponse from(ImportBatch b) {
        return new ImportBatchResponse(
                b.getId(),
                b.getDataSource().getCode(),
                b.getDataSource().getName(),
                b.getDataSource().isSynthetic(),
                b.getUploadedBy().getEmail(),
                b.getFileName(),
                b.getTotalRows(),
                b.getInsertedRows(),
                b.getSkippedRows(),
                b.getFailedRows(),
                b.getStatus(),
                b.getErrorSummary(),
                b.getCreatedAt()
        );
    }
}
