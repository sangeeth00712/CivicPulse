package com.civicpulse.ingestion;

public record CsvPreviewRowError(
        long rowNumber,
        String message
) {}
