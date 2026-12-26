package com.sairaj.document.orchestrator.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
public class ReportJobResponse {
    private UUID jobId;
    private String status;
    private String fileType;
    private LocalDate from;
    private LocalDate to;
    private String url;
    private String errorMessage;
    private Instant createdAt;
}
