package com.sairaj.document.orchestrator.controller;

import com.sairaj.document.orchestrator.dto.AuthenticatedUser;
import com.sairaj.document.orchestrator.dto.ReportJobResponse;
import com.sairaj.document.orchestrator.service.ReportOrchestrationService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportOrchestrationService reportOrchestrationService;

    public ReportController(ReportOrchestrationService reportOrchestrationService) {
        this.reportOrchestrationService = reportOrchestrationService;
    }

    /**
     * Requests a report. Returns 200 with a URL when the report is already in S3,
     * otherwise 202 with a job id that can be polled.
     */
    @PostMapping("/export")
    public ResponseEntity<ReportJobResponse> exportReport(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam String fileType,
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        ReportJobResponse response = reportOrchestrationService.requestReport(
                from, to, fileType, user.getId(), authorization
        );
        HttpStatus status = "COMPLETED".equals(response.getStatus())
                ? HttpStatus.OK
                : HttpStatus.ACCEPTED;
        return ResponseEntity.status(status).body(response);
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<ReportJobResponse> getReport(
            @PathVariable UUID jobId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(reportOrchestrationService.getReport(jobId, user.getId()));
    }

    @GetMapping
    public ResponseEntity<List<ReportJobResponse>> listReports(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(reportOrchestrationService.listReports(user.getId()));
    }
}
