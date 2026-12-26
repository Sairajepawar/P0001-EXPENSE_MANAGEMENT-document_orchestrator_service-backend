package com.sairaj.document.orchestrator.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class ErrorResponse {
    private String message;
    private LocalDate date;
}
