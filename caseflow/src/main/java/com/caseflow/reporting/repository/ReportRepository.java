package com.caseflow.reporting.repository;

import com.caseflow.reporting.entity.Report;
import com.caseflow.reporting.entity.Report.ReportScope;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByRequestedBy(Long userId);
    List<Report> findByScope(ReportScope scope);
    List<Report> findByScopeAndScopeValue(ReportScope scope, String scopeValue);
}
