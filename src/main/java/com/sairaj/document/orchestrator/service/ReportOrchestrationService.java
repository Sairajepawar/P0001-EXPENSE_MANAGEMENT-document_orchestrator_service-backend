package com.sairaj.document.orchestrator.service;

import com.sairaj.document.orchestrator.dto.ExpenseDetails;
import com.sairaj.document.orchestrator.dto.ReportGenerationMessage;
import com.sairaj.document.orchestrator.dto.ReportJobResponse;
import com.sairaj.document.orchestrator.exceptions.OwnershipViolationException;
import com.sairaj.document.orchestrator.model.ReportFileType;
import com.sairaj.document.orchestrator.model.ReportJob;
import com.sairaj.document.orchestrator.model.ReportStatus;
import com.sairaj.document.orchestrator.repository.ReportJobRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class ReportOrchestrationService {

    private final ReportJobRepository reportJobRepository;
    private final ExpenseServiceClient expenseServiceClient;
    private final ReportQueuePublisher reportQueuePublisher;
    private final S3Service s3Service;

    public ReportOrchestrationService(ReportJobRepository reportJobRepository,
                                      ExpenseServiceClient expenseServiceClient,
                                      ReportQueuePublisher reportQueuePublisher,
                                      S3Service s3Service) {
        this.reportJobRepository = reportJobRepository;
        this.expenseServiceClient = expenseServiceClient;
        this.reportQueuePublisher = reportQueuePublisher;
        this.s3Service = s3Service;
    }

    /**
     * Returns an existing report immediately if it is already in S3; otherwise
     * creates a job, fetches the expenses synchronously and publishes the job
     * to SQS for the generator.
    */
    public ReportJobResponse requestReport(LocalDate from,
                                           LocalDate to,
                                           String fileType,
                                           UUID userId,
                                           String authorization) {
        ReportFileType type = ReportFileType.from(fileType);
        validateRange(from, to);

        String s3Key = generateS3Key(userId, from, to, type);
        if (s3Service.fileExists(s3Key)) {
            log.info("Report {} already exists in S3, returning cached job", s3Key);
            ReportJob cached = newJob(userId, from, to, type, s3Key, ReportStatus.COMPLETED);
            cached = reportJobRepository.save(cached);
            return toResponse(cached);
        }

        ReportJob job = newJob(userId, from, to, type, s3Key, ReportStatus.PROCESSING);
        job = reportJobRepository.save(job);

        try {
            List<ExpenseDetails> expenses = expenseServiceClient.listExpenses(from, to, authorization);
            reportQueuePublisher.publish(
                    new ReportGenerationMessage(job.getId(), userId, type.name(), expenses)
            );
            return toResponse(job);
        } catch (Exception e) {
            log.error("Failed to start report job {}", job.getId(), e);
            // Reload so a fast generator callback that already completed the job is not overwritten.
            ReportJob current = reportJobRepository.findById(job.getId()).orElse(job);
            if (current.getStatus() != ReportStatus.COMPLETED) {
                current.setStatus(ReportStatus.FAILED);
                current.setErrorMessage(truncate(e.getMessage()));
                reportJobRepository.save(current);
            }
            throw new IllegalStateException("Failed to request report generation: " + e.getMessage(), e);
        }
    }

    @Transactional(readOnly = true)
    public ReportJobResponse getReport(UUID jobId, UUID userId) {
        ReportJob job = findJob(jobId);
        assertOwnership(job, userId);
        return toResponse(job);
    }

    @Transactional(readOnly = true)
    public List<ReportJobResponse> listReports(UUID userId) {
        return reportJobRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Called by the generator over the internal HTTP callback. Idempotent so a
     * retried callback does not overwrite an already completed report.
     */
    @Transactional
    public void completeReport(UUID jobId, byte[] report) {
        ReportJob job = findJob(jobId);
        if (job.getStatus() == ReportStatus.COMPLETED) {
            log.info("Report job {} already completed, ignoring duplicate result", jobId);
            return;
        }
        s3Service.uploadByteArray(report, job.getS3Key(), job.getFileType().getContentType());
        job.setStatus(ReportStatus.COMPLETED);
        job.setErrorMessage(null);
        reportJobRepository.save(job);
        log.info("Report job {} completed and uploaded to {}", jobId, job.getS3Key());
    }

    @Transactional
    public void failReport(UUID jobId, String message) {
        ReportJob job = findJob(jobId);
        if (job.getStatus() == ReportStatus.COMPLETED) {
            log.warn("Ignoring failure for already completed report job {}", jobId);
            return;
        }
        job.setStatus(ReportStatus.FAILED);
        job.setErrorMessage(truncate(message));
        reportJobRepository.save(job);
        log.warn("Report job {} marked as FAILED: {}", jobId, message);
    }

    private ReportJob newJob(UUID userId,
                             LocalDate from,
                             LocalDate to,
                             ReportFileType type,
                             String s3Key,
                             ReportStatus status) {
        ReportJob job = new ReportJob();
        job.setUserId(userId);
        job.setFromDate(from);
        job.setToDate(to);
        job.setFileType(type);
        job.setS3Key(s3Key);
        job.setStatus(status);
        return job;
    }

    private ReportJob findJob(UUID jobId) {
        return reportJobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException("Report job doesn't exists"));
    }

    private void assertOwnership(ReportJob job, UUID userId) {
        if (!job.getUserId().equals(userId)) {
            throw new OwnershipViolationException("Access denied: this report is not associated with the current user.");
        }
    }

    private ReportJobResponse toResponse(ReportJob job) {
        String url = null;
        if (job.getStatus() == ReportStatus.COMPLETED && job.getS3Key() != null) {
            url = s3Service.retrieveFile(job.getS3Key());
        }
        return ReportJobResponse.builder()
                .jobId(job.getId())
                .status(job.getStatus().name())
                .fileType(job.getFileType().getValue())
                .from(job.getFromDate())
                .to(job.getToDate())
                .url(url)
                .errorMessage(job.getErrorMessage())
                .createdAt(job.getCreatedAt())
                .build();
    }

    private void validateRange(LocalDate from, LocalDate to) {
        if ((from == null) != (to == null)) {
            throw new IllegalArgumentException("Provide both 'from' and 'to', or neither");
        }
        if (from != null && from.isAfter(to)) {
            throw new IllegalArgumentException("'from' must not be after 'to'");
        }
    }

    private String generateS3Key(UUID userId, LocalDate from, LocalDate to, ReportFileType type) {
        String range = (from == null || to == null) ? "complete" : from + "_" + to;
        return "reports/" + userId + "/" + range + "." + type.getValue();
    }

    private String truncate(String message) {
        if (message == null) {
            return "Unknown error";
        }
        return message.length() > 2000 ? message.substring(0, 2000) : message;
    }
}
