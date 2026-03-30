package com.caseflow.reporting.service.impl;

import com.caseflow.appeals.entity.Review.ReviewOutcome;
import com.caseflow.appeals.repository.AppealRepository;
import com.caseflow.appeals.repository.ReviewRepository;
import com.caseflow.cases.entity.Case;
import com.caseflow.cases.entity.Document;
import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.cases.repository.DocumentRepository;
import com.caseflow.compliance.entity.ComplianceRecord.ComplianceResult;
import com.caseflow.compliance.repository.ComplianceRecordRepository;
import com.caseflow.hearing.entity.Hearing;
import com.caseflow.hearing.repository.HearingRepository;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.reporting.dto.ReportMetrics;
import com.caseflow.reporting.dto.ReportRequest;
import com.caseflow.reporting.dto.ReportResponse;
import com.caseflow.reporting.entity.Report;
import com.caseflow.reporting.entity.Report.ReportScope;
import com.caseflow.reporting.exception.ReportNotFoundException;
import com.caseflow.reporting.repository.ReportRepository;
import com.caseflow.reporting.service.ReportService;
import com.caseflow.workflow.entity.SLARecord;
import com.caseflow.workflow.repository.SLARecordRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ReportServiceImpl implements ReportService {

    private final ReportRepository reportRepository;
    private final CaseRepository caseRepository;
    private final DocumentRepository documentRepository;
    private final HearingRepository hearingRepository;
    private final SLARecordRepository slaRecordRepository;
    private final AppealRepository appealRepository;
    private final ReviewRepository reviewRepository;
    private final ComplianceRecordRepository complianceRecordRepository;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Override
    public ReportResponse generateReport(ReportRequest request) {
        log.info("Generating report: scope={}, value={}", request.getScope(), request.getScopeValue());

        ReportMetrics metrics = aggregateMetrics(request.getScope(), request.getScopeValue());

        String metricsJson;
        try { metricsJson = objectMapper.writeValueAsString(metrics); }
        catch (JsonProcessingException e) { metricsJson = metrics.toString(); }

        Report report = Report.builder()
                .scope(request.getScope()).scopeValue(request.getScopeValue())
                .metrics(metricsJson).generatedDate(LocalDate.now())
                .requestedBy(request.getRequestedBy()).build();

        report = reportRepository.save(report);

        auditLogService.log(request.getRequestedBy(), "REPORT_GENERATED",
                "ReportID:" + report.getReportId() + ",Scope:" + request.getScope());

        return toResponse(report, metrics);
    }

    private ReportMetrics aggregateMetrics(ReportScope scope, String scopeValue) {
        List<Case> allCases = caseRepository.findAll();
        long totalFiled  = allCases.size();
        long active      = allCases.stream().filter(c -> c.getStatus() == Case.CaseStatus.ACTIVE).count();
        long closed      = allCases.stream().filter(c -> c.getStatus() == Case.CaseStatus.CLOSED).count();
        long adjourned   = allCases.stream().filter(c -> c.getStatus() == Case.CaseStatus.ADJOURNED).count();

        List<Document> allDocs = documentRepository.findAll();
        long totalDocs    = allDocs.size();
        long verifiedDocs = allDocs.stream().filter(d -> d.getVerificationStatus() == Document.VerificationStatus.VERIFIED).count();
        long rejectedDocs = allDocs.stream().filter(d -> d.getVerificationStatus() == Document.VerificationStatus.REJECTED).count();
        double docVerifRate  = totalDocs > 0 ? round((double) verifiedDocs / totalDocs) : 0.0;
        double docRejectRate = totalDocs > 0 ? round((double) rejectedDocs / totalDocs) : 0.0;
        double clearanceRate = (closed + active) > 0 ? round((double) closed / (closed + active)) : 0.0;

        List<Hearing> allHearings = hearingRepository.findAll();
        long totalHearings     = allHearings.size();
        long completedHearings = allHearings.stream().filter(h -> h.getStatus() == Hearing.HearingStatus.COMPLETED).count();
        long rescheduled       = allHearings.stream().filter(h -> h.getStatus() == Hearing.HearingStatus.RESCHEDULED).count();
        double hearingComplRate = totalHearings > 0 ? round((double) completedHearings / totalHearings) : 0.0;

        List<SLARecord> allSla = slaRecordRepository.findAll();
        long totalSla    = allSla.size();
        long slaBreached = allSla.stream().filter(s -> s.getStatus() == SLARecord.SLAStatus.BREACHED).count();
        double slaAdherence = totalSla > 0 ? round((double) (totalSla - slaBreached) / totalSla) : 0.0;

        long totalAppeals    = appealRepository.count();
        long appealsUpheld   = reviewRepository.countByOutcome(ReviewOutcome.APPEAL_UPHELD);
        long appealsDismissed = reviewRepository.countByOutcome(ReviewOutcome.APPEAL_DISMISSED);
        double appealRate    = closed > 0 ? round((double) totalAppeals / closed) : 0.0;

        long totalChecks  = complianceRecordRepository.count();
        long compPasses   = complianceRecordRepository.countByResult(ComplianceResult.PASS);
        long compFailures = complianceRecordRepository.countByResult(ComplianceResult.FAIL);
        double compPassRate = totalChecks > 0 ? round((double) compPasses / totalChecks) : 0.0;

        return ReportMetrics.builder()
                .totalCasesFiled(totalFiled).casesActive(active).casesClosed(closed).casesAdjourned(adjourned)
                .totalDocuments(totalDocs).documentVerificationRate(docVerifRate)
                .documentRejectionRate(docRejectRate).caseClearanceRate(clearanceRate)
                .totalHearingsScheduled(totalHearings).hearingsCompleted(completedHearings)
                .hearingsRescheduled(rescheduled).hearingCompletionRate(hearingComplRate)
                .totalSlaRecords(totalSla).slaBreaches(slaBreached).slaAdherenceRate(slaAdherence)
                .totalAppeals(totalAppeals).appealsUpheld(appealsUpheld).appealsDismissed(appealsDismissed)
                .appealRate(appealRate).totalComplianceChecks(totalChecks).compliancePasses(compPasses)
                .complianceFailures(compFailures).compliancePassRate(compPassRate)
                .build();
    }

    @Override @Transactional(readOnly = true)
    public ReportResponse getReportById(Long reportId) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ReportNotFoundException("Report not found: #" + reportId));
        return toResponse(report, parseMetrics(report.getMetrics()));
    }

    @Override @Transactional(readOnly = true)
    public List<ReportResponse> getReportsByAdmin(Long adminId) {
        return reportRepository.findByRequestedBy(adminId).stream()
                .map(r -> toResponse(r, parseMetrics(r.getMetrics()))).collect(Collectors.toList());
    }

    @Override @Transactional(readOnly = true)
    public List<ReportResponse> getReportsByScope(ReportScope scope) {
        return reportRepository.findByScope(scope).stream()
                .map(r -> toResponse(r, parseMetrics(r.getMetrics()))).collect(Collectors.toList());
    }

    private double round(double val) { return Math.round(val * 10000.0) / 10000.0; }

    private ReportMetrics parseMetrics(String json) {
        try { return objectMapper.readValue(json, ReportMetrics.class); }
        catch (Exception e) { return ReportMetrics.builder().build(); }
    }

    private ReportResponse toResponse(Report r, ReportMetrics metrics) {
        return ReportResponse.builder()
                .reportId(r.getReportId()).scope(r.getScope()).scopeValue(r.getScopeValue())
                .metrics(metrics).generatedDate(r.getGeneratedDate()).requestedBy(r.getRequestedBy()).build();
    }
}
