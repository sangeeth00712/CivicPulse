package com.civicpulse.ingestion;

import com.civicpulse.audit.AuditService;
import com.civicpulse.common.BadRequestException;
import com.civicpulse.common.ConflictException;
import com.civicpulse.common.GeoValidator;
import com.civicpulse.common.ResourceNotFoundException;
import com.civicpulse.department.Area;
import com.civicpulse.department.AreaRepository;
import com.civicpulse.department.Category;
import com.civicpulse.department.CategoryRepository;
import com.civicpulse.evidence.ImageSignatureValidator;
import com.civicpulse.issue.*;
import com.civicpulse.user.User;
import com.civicpulse.user.UserRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class CsvImportService {

    private static final long MAX_CSV_BYTES = 5L * 1024 * 1024;
    private static final List<String> REQUIRED_HEADERS = List.of(
            "title", "description", "category", "area", "latitude", "longitude", "reported_at"
    );
    private static final DateTimeFormatter SPACE_DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final DataSourceRepository dataSourceRepository;
    private final ImportBatchRepository importBatchRepository;
    private final CategoryRepository categoryRepository;
    private final AreaRepository areaRepository;
    private final IssueRepository issueRepository;
    private final UserRepository userRepository;
    private final TrackingIdGenerator trackingIdGenerator;
    private final IssueService issueService;
    private final CategoryNormalizer categoryNormalizer;
    private final AuditService auditService;

    public CsvImportService(DataSourceRepository dataSourceRepository,
                            ImportBatchRepository importBatchRepository,
                            CategoryRepository categoryRepository,
                            AreaRepository areaRepository,
                            IssueRepository issueRepository,
                            UserRepository userRepository,
                            TrackingIdGenerator trackingIdGenerator,
                            IssueService issueService,
                            CategoryNormalizer categoryNormalizer,
                            AuditService auditService) {
        this.dataSourceRepository = dataSourceRepository;
        this.importBatchRepository = importBatchRepository;
        this.categoryRepository = categoryRepository;
        this.areaRepository = areaRepository;
        this.issueRepository = issueRepository;
        this.userRepository = userRepository;
        this.trackingIdGenerator = trackingIdGenerator;
        this.issueService = issueService;
        this.categoryNormalizer = categoryNormalizer;
        this.auditService = auditService;
    }

    private record ParsedIssueRow(
            String title,
            String description,
            Category category,
            Area area,
            String areaName,
            BigDecimal latitude,
            BigDecimal longitude,
            Instant reportedAt,
            String reporterLabel
    ) {}

    private record ParseOutcome(
            String fileName,
            String fileSha256,
            boolean duplicateFile,
            int totalRows,
            List<ParsedIssueRow> validRows,
            List<CsvPreviewRowError> rowErrors,
            Map<String, Integer> categoryCounts
    ) {}

    @Transactional(readOnly = true)
    public CsvPreviewResponse previewCsv(MultipartFile file, String dataSourceCode) {
        DataSource dataSource = resolveDataSource(dataSourceCode);
        ParseOutcome outcome = parseCsv(file);
        return new CsvPreviewResponse(
                outcome.fileName(),
                dataSource.getCode(),
                dataSource.isSynthetic(),
                outcome.duplicateFile(),
                outcome.totalRows(),
                outcome.validRows().size(),
                outcome.rowErrors().size(),
                outcome.categoryCounts(),
                outcome.rowErrors().stream().limit(50).toList()
        );
    }

    @Transactional
    public ImportBatchResponse importCsv(MultipartFile file, String dataSourceCode, Long adminUserId) {
        DataSource dataSource = resolveDataSource(dataSourceCode);
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));

        ParseOutcome outcome = parseCsv(file);
        if (outcome.duplicateFile()) {
            throw new ConflictException("This CSV file has already been imported (duplicate SHA-256 checksum).");
        }
        if (outcome.validRows().isEmpty()) {
            throw new BadRequestException("No valid rows found to import. Fix row errors and try again.");
        }

        ImportBatch batch = new ImportBatch();
        batch.setDataSource(dataSource);
        batch.setUploadedBy(admin);
        batch.setFileName(outcome.fileName());
        batch.setFileSha256(outcome.fileSha256());
        batch.setTotalRows(outcome.totalRows());
        batch.setInsertedRows(outcome.validRows().size());
        batch.setSkippedRows(outcome.rowErrors().size());
        batch.setFailedRows(outcome.rowErrors().size());
        batch.setStatus(outcome.rowErrors().isEmpty() ? "COMPLETED" : "COMPLETED_WITH_WARNINGS");
        batch.setErrorSummary(formatErrorSummary(outcome.rowErrors()));
        ImportBatch savedBatch = importBatchRepository.save(batch);

        SlaPolicy deadlines = issueService.deadlinePolicy();
        IntakePriority priority = issueService.intakePriority();
        java.time.Instant intakeTime = java.time.Instant.now();
        for (ParsedIssueRow row : outcome.validRows()) {
            Issue issue = new Issue();
            issue.setTrackingId(trackingIdGenerator.nextTrackingId());
            issue.setTitle(row.title());
            issue.setDescription(row.description());
            issue.setCategory(row.category());
            issue.setArea(row.area());
            issue.setAreaName(row.areaName());
            issue.setLatitude(row.latitude());
            issue.setLongitude(row.longitude());
            issue.setDataSource(dataSource);
            issue.setImportBatch(savedBatch);
            issue.setReporter(null);
            issue.setReporterLabel(row.reporterLabel());
            issue.setVerificationStatus(VerificationStatus.PENDING);
            issue.setDepartment(row.category().getDefaultDepartment());
            issue.setStatus(IssueStatus.SUBMITTED);
            issue.setSynthetic(dataSource.isSynthetic());
            issue.setReportedAt(row.reportedAt());

            priority.apply(issue, intakeTime);
            deadlines.assign(issue);
            Issue savedIssue = issueRepository.save(issue);
            issueService.recordHistory(savedIssue, null, IssueStatus.SUBMITTED.name(), admin,
                    "Imported from " + dataSource.getCode() + " batch #" + savedBatch.getId());
        }

        auditService.log(admin, "CSV_IMPORTED", "IMPORT_BATCH", String.valueOf(savedBatch.getId()),
                "Imported " + savedBatch.getInsertedRows() + "/" + savedBatch.getTotalRows()
                        + " rows into source " + dataSource.getCode());
        return ImportBatchResponse.from(savedBatch);
    }

    @Transactional(readOnly = true)
    public List<DataSourceResponse> listDataSources() {
        return dataSourceRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(DataSourceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ImportBatchResponse> listImportBatches() {
        return importBatchRepository.findAllOrderByCreatedAtDesc()
                .stream()
                .map(ImportBatchResponse::from)
                .toList();
    }

    private DataSource resolveDataSource(String code) {
        if (code == null || code.isBlank()) {
            throw new BadRequestException("dataSourceCode is required");
        }
        return dataSourceRepository.findByCode(code.trim().toUpperCase(Locale.ROOT))
                .filter(DataSource::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Active data source not found: " + code));
    }

    private ParseOutcome parseCsv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("CSV file must not be empty");
        }
        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.csv";
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new BadRequestException("Only .csv files are supported");
        }
        if (file.getSize() > MAX_CSV_BYTES) {
            throw new BadRequestException("CSV file exceeds 5 MB limit");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read CSV file");
        }
        String fileSha256 = ImageSignatureValidator.sha256Hex(bytes);
        boolean duplicateFile = importBatchRepository.existsByFileSha256(fileSha256);

        Map<String, Category> categoryByCode = new HashMap<>();
        for (Category c : categoryRepository.findAllActiveWithDepartment()) {
            categoryByCode.put(c.getCode(), c);
        }
        Map<String, Area> areaByNameLower = new HashMap<>();
        for (Area a : areaRepository.findByActiveTrueOrderByNameAsc()) {
            areaByNameLower.put(a.getName().toLowerCase(Locale.ROOT), a);
        }

        List<ParsedIssueRow> validRows = new ArrayList<>();
        List<CsvPreviewRowError> rowErrors = new ArrayList<>();
        Map<String, Integer> categoryCounts = new LinkedHashMap<>();
        int totalRows = 0;

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .setIgnoreHeaderCase(true)
                .build();

        try (CSVParser parser = new CSVParser(
                new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8), format)) {

            Map<String, Integer> headerMap = parser.getHeaderMap();
            if (headerMap == null) {
                throw new BadRequestException("CSV file is missing a header row");
            }
            for (String required : REQUIRED_HEADERS) {
                if (!headerMap.containsKey(required)) {
                    throw new BadRequestException("Missing required CSV column: " + required);
                }
            }

            for (CSVRecord record : parser) {
                totalRows++;
                long rowNum = record.getRecordNumber() + 1;
                try {
                    ParsedIssueRow parsed = parseRecord(record, categoryByCode, areaByNameLower);
                    validRows.add(parsed);
                    categoryCounts.merge(parsed.category().getCode(), 1, Integer::sum);
                } catch (RuntimeException ex) {
                    rowErrors.add(new CsvPreviewRowError(rowNum, ex.getMessage()));
                }
            }
        } catch (BadRequestException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new BadRequestException("Malformed CSV structure: " + ex.getMessage());
        }

        return new ParseOutcome(fileName, fileSha256, duplicateFile, totalRows, validRows, rowErrors, categoryCounts);
    }

    private ParsedIssueRow parseRecord(CSVRecord record,
                                       Map<String, Category> categoryByCode,
                                       Map<String, Area> areaByNameLower) {
        String title = requireField(record, "title", 5, 200);
        String description = requireField(record, "description", 10, 4000);
        String rawCategory = requireField(record, "category", 2, 120);
        String rawArea = requireField(record, "area", 2, 120);
        String rawLat = requireField(record, "latitude", 1, 30);
        String rawLng = requireField(record, "longitude", 1, 30);
        String rawReportedAt = requireField(record, "reported_at", 8, 40);

        String normalizedCode = categoryNormalizer.normalize(rawCategory)
                .orElseThrow(() -> new BadRequestException("Unrecognized category '" + rawCategory + "'"));
        Category category = categoryByCode.get(normalizedCode);
        if (category == null) {
            throw new BadRequestException("Normalized category '" + normalizedCode + "' is inactive or missing");
        }

        BigDecimal lat;
        BigDecimal lng;
        try {
            lat = new BigDecimal(rawLat);
            lng = new BigDecimal(rawLng);
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid numeric coordinates");
        }
        GeoValidator.validateCoordinates(lat, lng);

        Instant reportedAt = parseTimestamp(rawReportedAt);
        Area matchedArea = areaByNameLower.get(rawArea.toLowerCase(Locale.ROOT));
        String areaName = matchedArea != null ? matchedArea.getName() : rawArea;

        String reporterLabel = record.isMapped("reporter_label") && !record.get("reporter_label").isBlank()
                ? record.get("reporter_label").trim()
                : "Imported Record";

        return new ParsedIssueRow(title, description, category, matchedArea, areaName, lat, lng, reportedAt, reporterLabel);
    }

    private String requireField(CSVRecord record, String name, int minLen, int maxLen) {
        String val = record.get(name);
        if (val == null || val.isBlank()) {
            throw new BadRequestException("Missing required field '" + name + "'");
        }
        String trimmed = val.trim();
        if (trimmed.length() < minLen || trimmed.length() > maxLen) {
            throw new BadRequestException("Field '" + name + "' length must be between " + minLen + " and " + maxLen);
        }
        return trimmed;
    }

    private Instant parseTimestamp(String raw) {
        try {
            return Instant.parse(raw);
        } catch (DateTimeParseException ignored) {}
        try {
            return LocalDateTime.parse(raw, SPACE_DT).toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException ignored) {}
        try {
            return LocalDate.parse(raw, DateTimeFormatter.ISO_LOCAL_DATE).atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (DateTimeParseException ignored) {}
        throw new BadRequestException("Invalid reported_at timestamp '" + raw + "' (expected ISO-8601 UTC or yyyy-MM-dd HH:mm:ss)");
    }

    private String formatErrorSummary(List<CsvPreviewRowError> errors) {
        if (errors.isEmpty()) {
            return null;
        }
        return errors.stream()
                .limit(20)
                .map(e -> "Row " + e.rowNumber() + ": " + e.message())
                .reduce((a, b) -> a + "; " + b)
                .orElse(null);
    }
}
