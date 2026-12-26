package com.sairaj.document.orchestrator.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ExpenseDetails {
    private double amount;
    private String category;
    private String description;
    private LocalDate expenseDate;
}
