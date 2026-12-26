package com.sairaj.document.orchestrator.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * Message published to SQS for the document generator.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReportGenerationMessage {
    private UUID jobId;
    private UUID userId;
    private String fileType;
    private List<ExpenseDetails> expenses;
}
