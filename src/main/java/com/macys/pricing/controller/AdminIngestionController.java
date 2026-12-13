package com.macys.pricing.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/ingestion")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
@Tag(name = "Admin Ingestion APIs", description = "Endpoints for triggering and monitoring BigQuery ingestion pipelines")
public class AdminIngestionController {

    private final JdbcTemplate jdbcTemplate;

    @Value("${pricing.ingestion.service-url:http://localhost:8081}")
    private String ingestionServiceUrl;

    @PostMapping("/trigger")
    @Operation(summary = "Trigger pull ingestion run via the Ingestion Microservice", 
               description = "Dispatches ingestion request (INCREMENTAL, FULL, or PILOT) to the Cloud Run Ingestion Service")
    public ResponseEntity<Map<String, Object>> triggerIngestion(
            @Parameter(description = "Ingestion Type: INCREMENTAL, FULL, or PILOT", example = "INCREMENTAL")
            @RequestParam(defaultValue = "INCREMENTAL") String type,
            @Parameter(description = "Maximum batch limit", example = "500")
            @RequestParam(defaultValue = "500") int limit) {

        log.info("Dispatching ingestion trigger: type={}, limit={}, targetService={}", type, limit, ingestionServiceUrl);
        try {
            RestClient restClient = RestClient.create();
            @SuppressWarnings("unchecked")
            Map<String, Object> result = restClient.post()
                    .uri(ingestionServiceUrl + "/api/v1/ingestion/run?type={type}&limit={limit}", type, limit)
                    .retrieve()
                    .body(Map.class);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Failed to trigger ingestion service at {}: {}", ingestionServiceUrl, e.getMessage());
            Map<String, Object> errorResponse = new LinkedHashMap<>();
            errorResponse.put("status", "TRIGGER_FAILED");
            errorResponse.put("message", "Could not reach Ingestion Service: " + e.getMessage());
            errorResponse.put("targetUrl", ingestionServiceUrl);
            return ResponseEntity.status(502).body(errorResponse);
        }
    }

    @GetMapping("/status")
    @Operation(summary = "Get overall ingestion pipeline status and latest active watermarks")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> response = new LinkedHashMap<>();

        List<Map<String, Object>> watermarks = jdbcTemplate.queryForList(
                "SELECT dataset_name, last_watermark, updated_at FROM ingestion_watermarks ORDER BY updated_at DESC");

        List<Map<String, Object>> recentRuns = jdbcTemplate.queryForList(
                "SELECT run_id, run_type, status, source_watermark, start_time, end_time, " +
                "rows_extracted, rows_inserted, rows_updated, rows_unchanged, rows_rejected, error_summary " +
                "FROM ingestion_runs ORDER BY start_time DESC LIMIT 5");

        response.put("service", "pricing-service");
        response.put("ingestionServiceUrl", ingestionServiceUrl);
        response.put("watermarks", watermarks);
        response.put("recentRuns", recentRuns);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/runs")
    @Operation(summary = "Get execution history of ingestion runs")
    public ResponseEntity<List<Map<String, Object>>> getRuns(
            @Parameter(description = "Maximum number of runs to return", example = "20")
            @RequestParam(defaultValue = "20") int limit) {

        List<Map<String, Object>> runs = jdbcTemplate.queryForList(
                "SELECT run_id, run_type, status, source_watermark, start_time, end_time, " +
                "rows_extracted, rows_inserted, rows_updated, rows_unchanged, rows_rejected, error_summary " +
                "FROM ingestion_runs ORDER BY start_time DESC LIMIT ?", limit);

        return ResponseEntity.ok(runs);
    }

    @GetMapping("/runs/{runId}")
    @Operation(summary = "Get detailed execution metrics and rejected rows for a specific ingestion run")
    public ResponseEntity<Map<String, Object>> getRunDetails(
            @Parameter(description = "Ingestion Run ID", example = "1")
            @PathVariable Long runId) {

        List<Map<String, Object>> runList = jdbcTemplate.queryForList(
                "SELECT * FROM ingestion_runs WHERE run_id = ?", runId);

        if (runList.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> response = new LinkedHashMap<>(runList.get(0));

        List<Map<String, Object>> errors = jdbcTemplate.queryForList(
                "SELECT error_id, record_identifier, error_reason, raw_payload, created_at " +
                "FROM ingestion_errors WHERE run_id = ? ORDER BY created_at ASC", runId);

        response.put("errors", errors);
        return ResponseEntity.ok(response);
    }
}
