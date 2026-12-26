package com.sairaj.document.orchestrator.controller;

import com.sairaj.document.orchestrator.service.ReportOrchestrationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * Internal endpoints used only by the document generator. Access is guarded by
 * the internal API key filter configured in SecurityConfiguration.
 */
@RestController
@RequestMapping("/internal/reports")
public class InternalReportController {

    private final ReportOrchestrationService reportOrchestrationService;

    public InternalReportController(ReportOrchestrationService reportOrchestrationService) {
        this.reportOrchestrationService = reportOrchestrationService;
    }

    @PostMapping("/{jobId}/result")
    public ResponseEntity<Void> uploadResult(@PathVariable UUID jobId,
                                             @RequestBody byte[] report) {
        reportOrchestrationService.completeReport(jobId, report);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{jobId}/failure")
    public ResponseEntity<Void> reportFailure(@PathVariable UUID jobId,
                                              @RequestBody(required = false) Map<String, String> payload) {
        String message = payload == null
                ? "Report generation failed"
                : payload.getOrDefault("message", "Report generation failed");
        reportOrchestrationService.failReport(jobId, message);
        return ResponseEntity.ok().build();
    }
}
