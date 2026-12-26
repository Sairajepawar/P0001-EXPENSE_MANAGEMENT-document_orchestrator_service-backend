package com.sairaj.document.orchestrator.service;

import com.sairaj.document.orchestrator.dto.ExpenseDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;

/**
 * Synchronous call to the expense service. The caller's bearer token is
 * forwarded so the expense service can authorize and scope the query.
 */
@Service
public class ExpenseServiceClient {

    private final RestClient restClient;

    public ExpenseServiceClient(@Value("${expense.service.base-url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    public List<ExpenseDetails> listExpenses(LocalDate from, LocalDate to, String authorization) {
        List<ExpenseDetails> expenses = restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/api/expense/list");
                    if (from != null) {
                        uriBuilder.queryParam("from", from);
                    }
                    if (to != null) {
                        uriBuilder.queryParam("to", to);
                    }
                    return uriBuilder.build();
                })
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .body(new ParameterizedTypeReference<List<ExpenseDetails>>() {});

        return expenses == null ? List.of() : expenses;
    }
}
