package com.caseflow.reporting.service;

import com.caseflow.appeals.repository.AppealRepository;
import com.caseflow.appeals.repository.ReviewRepository;
import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.cases.repository.DocumentRepository;
import com.caseflow.compliance.repository.ComplianceRecordRepository;
import com.caseflow.hearing.repository.HearingRepository;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.reporting.dto.ReportRequest;
import com.caseflow.reporting.dto.ReportResponse;
import com.caseflow.reporting.entity.Report;
import com.caseflow.reporting.exception.ReportNotFoundException;
import com.caseflow.reporting.repository.ReportRepository;
import com.caseflow.reporting.service.impl.ReportServiceImpl;
import com.caseflow.workflow.repository.SLARecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock private ReportRepository reportRepository;
    @Mock private CaseRepository caseRepository;
    @Mock private DocumentRepository documentRepository;
    @Mock private HearingRepository hearingRepository;
    @Mock private SLARecordRepository slaRecordRepository;
    @Mock private AppealRepository appealRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private ComplianceRecordRepository complianceRecordRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private ObjectMapper objectMapper;

    @InjectMocks private ReportServiceImpl reportService;

    @Test
    void getReportById_notFound_throws() {
        when(reportRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ReportNotFoundException.class, () -> reportService.getReportById(99L));
    }

    @Test
    void generateReport_success() throws Exception {
        ReportRequest request = new ReportRequest();
        request.setRequestedBy(1L); request.setScope(Report.ReportScope.COURT);
        request.setScopeValue("Main Court");

        when(caseRepository.findAll()).thenReturn(Collections.emptyList());
        when(documentRepository.findAll()).thenReturn(Collections.emptyList());
        when(hearingRepository.findAll()).thenReturn(Collections.emptyList());
        when(slaRecordRepository.findAll()).thenReturn(Collections.emptyList());
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");

        Report report = Report.builder().reportId(1L).scope(Report.ReportScope.COURT)
                .scopeValue("Main Court").metrics("{}").generatedDate(LocalDate.now())
                .requestedBy(1L).build();
        when(reportRepository.save(any())).thenReturn(report);

        ReportResponse response = reportService.generateReport(request);
        assertNotNull(response);
        assertEquals(1L, response.getReportId());
    }
}
