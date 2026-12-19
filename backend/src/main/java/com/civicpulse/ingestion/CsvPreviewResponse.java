package com.civicpulse.ingestion;

import java.util.List;
import java.util.Map;

public record CsvPreviewResponse(
        String fileName,
        String dataSourceCode,
        boolean synthetic,
        boolean duplicateFileAlreadyImported,
        int totalRows,
        int validRows,
        int failedRows,
        Map<String, Integer> normalizedCategoryCounts,
        List<CsvPreviewRowError> rowErrors
) {}
