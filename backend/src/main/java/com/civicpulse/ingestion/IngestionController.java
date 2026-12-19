package com.civicpulse.ingestion;

import com.civicpulse.security.UserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class IngestionController {

    private final CsvImportService csvImportService;

    public IngestionController(CsvImportService csvImportService) {
        this.csvImportService = csvImportService;
    }

    @GetMapping("/data-sources")
    public List<DataSourceResponse> listDataSources() {
        return csvImportService.listDataSources();
    }

    @GetMapping("/imports")
    public List<ImportBatchResponse> listImportBatches() {
        return csvImportService.listImportBatches();
    }

    @PostMapping(value = "/import/csv/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvPreviewResponse previewCsv(@RequestParam("file") MultipartFile file,
                                         @RequestParam("dataSourceCode") String dataSourceCode) {
        return csvImportService.previewCsv(file, dataSourceCode);
    }

    @PostMapping(value = "/import/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportBatchResponse> importCsv(@RequestParam("file") MultipartFile file,
                                                         @RequestParam("dataSourceCode") String dataSourceCode,
                                                         @AuthenticationPrincipal UserPrincipal principal) {
        ImportBatchResponse batch = csvImportService.importCsv(file, dataSourceCode, principal.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(batch);
    }
}
