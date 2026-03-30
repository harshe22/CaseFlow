package com.caseflow.reporting.service;

import com.caseflow.reporting.dto.ReportRequest;
import com.caseflow.reporting.dto.ReportResponse;
import com.caseflow.reporting.entity.Report.ReportScope;

import java.util.List;

public interface ReportService {
    ReportResponse generateReport(ReportRequest request);
    ReportResponse getReportById(Long reportId);
    List<ReportResponse> getReportsByAdmin(Long adminId);
    List<ReportResponse> getReportsByScope(ReportScope scope);
}
