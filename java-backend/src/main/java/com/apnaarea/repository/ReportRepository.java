package com.apnaarea.repository;

import com.apnaarea.domain.Report;
import com.apnaarea.domain.ReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ReportRepository extends JpaRepository<Report, UUID> {
    List<Report> findByStatusOrderByCreatedAtAsc(ReportStatus status);
    List<Report> findByReporterIdOrderByCreatedAtDesc(UUID reporterId);
}
