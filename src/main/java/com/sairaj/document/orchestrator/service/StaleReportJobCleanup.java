package com.sairaj.document.orchestrator.service;

import com.sairaj.document.orchestrator.model.ReportJob;
import com.sairaj.document.orchestrator.model.ReportStatus;
import com.sairaj.document.orchestrator.repository.ReportJobRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Safety net: a job left PROCESSING beyond the timeout (for example because the
 * generator repeatedly failed to deliver) is marked FAILED so clients do not
 * poll forever.
 */
@Slf4j
@Component
public class StaleReportJobCleanup {

    private final ReportJobRepository reportJobRepository;

    @Value("${reports.processing-timeout-minutes:15}")
    private long processingTimeoutMinutes;

    public StaleReportJobCleanup(ReportJobRepository reportJobRepository) {
        this.reportJobRepository = reportJobRepository;
    }

    @Scheduled(fixedDelayString = "${reports.cleanup-interval-ms:60000}")
    @Transactional
    public void failStaleJobs() {
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(processingTimeoutMinutes));
        List<ReportJob> staleJobs =
                reportJobRepository.findByStatusAndUpdatedAtBefore(ReportStatus.PROCESSING, cutoff);
        if (staleJobs.isEmpty()) {
            return;
        }
        staleJobs.forEach(job -> {
            job.setStatus(ReportStatus.FAILED);
            job.setErrorMessage("Report generation timed out");
        });
        reportJobRepository.saveAll(staleJobs);
        log.warn("Marked {} stale report jobs as FAILED", staleJobs.size());
    }
}
