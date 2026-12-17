package com.tds.digitization.repository;

import com.tds.digitization.model.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findAllByOrderByExportedAtDesc();
}
