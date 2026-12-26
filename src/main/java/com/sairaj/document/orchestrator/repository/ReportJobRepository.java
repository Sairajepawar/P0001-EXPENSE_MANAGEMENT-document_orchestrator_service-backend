package com.sairaj.document.orchestrator.repository;

import com.sairaj.document.orchestrator.model.ReportJob;
import com.sairaj.document.orchestrator.model.ReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ReportJobRepository extends JpaRepository<ReportJob, UUID> {
    List<ReportJob> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<ReportJob> findByStatusAndUpdatedAtBefore(ReportStatus status, Instant cutoff);
}
