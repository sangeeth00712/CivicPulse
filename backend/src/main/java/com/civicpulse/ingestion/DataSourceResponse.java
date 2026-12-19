package com.civicpulse.ingestion;

public record DataSourceResponse(
        Long id,
        String code,
        String name,
        String sourceType,
        String description,
        boolean synthetic,
        boolean active
) {
    public static DataSourceResponse from(DataSource ds) {
        return new DataSourceResponse(
                ds.getId(),
                ds.getCode(),
                ds.getName(),
                ds.getSourceType(),
                ds.getDescription(),
                ds.isSynthetic(),
                ds.isActive()
        );
    }
}
