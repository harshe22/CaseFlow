package com.caseflow.compliance.service.impl;

import com.caseflow.cases.entity.Document;
import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.cases.repository.DocumentRepository;
import com.caseflow.compliance.dto.*;
import com.caseflow.compliance.entity.Audit;
import com.caseflow.compliance.entity.Audit.AuditStatus;
import com.caseflow.compliance.entity.ComplianceRecord;
import com.caseflow.compliance.entity.ComplianceRecord.ComplianceResult;
import com.caseflow.compliance.entity.ComplianceRecord.ComplianceType;
import com.caseflow.compliance.exception.AuditNotFoundException;
import com.caseflow.compliance.exception.InvalidComplianceOperationException;
import com.caseflow.compliance.repository.AuditRepository;
import com.caseflow.compliance.repository.ComplianceRecordRepository;
import com.caseflow.compliance.service.ComplianceService;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.notifications.dto.NotificationRequest;
import com.caseflow.notifications.enums.NotificationCategory;
import com.caseflow.notifications.service.NotificationService;
import com.caseflow.workflow.entity.SLARecord;
import com.caseflow.workflow.repository.SLARecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ComplianceServiceImpl implements ComplianceService {

    private final ComplianceRecordRepository complianceRecordRepository;
    private final AuditRepository auditRepository;
    private final CaseRepository caseRepository;
    private final DocumentRepository documentRepository;
    private final SLARecordRepository slaRecordRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override
    public List<ComplianceRecordResponse> runComplianceCheck(ComplianceCheckRequest request) {
        List<Long> caseIds = request.getCaseIds();
        if (caseIds == null || caseIds.isEmpty()) {
            caseIds = caseRepository.findAll().stream()
                    .map(c -> c.getCaseId()).collect(Collectors.toList());
        }

        List<ComplianceRecord> results = new ArrayList<>();

        for (Long caseId : caseIds) {
            long total    = documentRepository.countByCaseId(caseId);
            long verified = documentRepository.countByCaseIdAndVerificationStatus(
                    caseId, Document.VerificationStatus.VERIFIED);
            boolean docsOk = total > 0 && total == verified;

            ComplianceRecord docRecord = ComplianceRecord.builder()
                    .caseId(caseId).type(ComplianceType.DOCUMENT)
                    .result(docsOk ? ComplianceResult.PASS : ComplianceResult.FAIL)
                    .date(LocalDate.now())
                    .notes(docsOk ? "All documents verified"
                            : "Total:" + total + " Verified:" + verified)
                    .build();
            results.add(complianceRecordRepository.save(docRecord));

            long breached = slaRecordRepository.findByCaseId(caseId).stream()
                    .filter(s -> s.getStatus() == SLARecord.SLAStatus.BREACHED).count();
            boolean slaOk = breached == 0;

            ComplianceRecord slaRecord = ComplianceRecord.builder()
                    .caseId(caseId).type(ComplianceType.PROCESS)
                    .result(slaOk ? ComplianceResult.PASS : ComplianceResult.FAIL)
                    .date(LocalDate.now())
                    .notes(slaOk ? "All SLA stages completed on time"
                            : breached + " SLA stage(s) breached")
                    .build();
            results.add(complianceRecordRepository.save(slaRecord));

            if (!docsOk || !slaOk) {
                notify(request.getAdminId(), caseId,
                        "Compliance failure for Case #" + caseId
                        + (!docsOk ? " [DOCUMENT: " + (total - verified) + " unverified]" : "")
                        + (!slaOk ? " [PROCESS: " + breached + " SLA breach(es)]" : ""),
                        NotificationCategory.COMPLIANCE);
            }
        }

        long failures = results.stream().filter(r -> r.getResult() == ComplianceResult.FAIL).count();
        auditLogService.log(request.getAdminId(), "COMPLIANCE_CHECK",
                "Cases:" + caseIds.size() + ",Failures:" + failures);

        return results.stream().map(this::toComplianceResponse).collect(Collectors.toList());
    }

    @Override @Transactional(readOnly = true)
    public List<ComplianceRecordResponse> getComplianceRecordsByCase(Long caseId) {
        return complianceRecordRepository.findByCaseId(caseId)
                .stream().map(this::toComplianceResponse).collect(Collectors.toList());
    }

    @Override
    public AuditResponse createAudit(AuditRequest request) {
        Audit audit = Audit.builder()
                .adminId(request.getAdminId()).scope(request.getScope())
                .findings(request.getFindings()).date(LocalDate.now())
                .status(AuditStatus.OPEN).build();

        audit = auditRepository.save(audit);
        auditLogService.log(request.getAdminId(), "AUDIT_CREATED",
                "AuditID:" + audit.getAuditId() + ",Scope:" + audit.getScope());

        return toAuditResponse(audit);
    }

    @Override
    public AuditResponse updateFindings(Long auditId, String findings) {
        Audit audit = findAuditOrThrow(auditId);
        if (audit.getStatus() == AuditStatus.CLOSED) {
            throw new InvalidComplianceOperationException("Cannot update a CLOSED audit #" + auditId);
        }
        audit.setFindings(findings);
        return toAuditResponse(auditRepository.save(audit));
    }

    @Override
    public AuditResponse closeAudit(Long auditId, Long adminId) {
        Audit audit = findAuditOrThrow(auditId);
        audit.setStatus(AuditStatus.CLOSED);
        audit.setDate(LocalDate.now());
        auditRepository.save(audit);

        notify(adminId, null, "Audit #" + auditId + " closed. Scope: " + audit.getScope(),
                NotificationCategory.COMPLIANCE);
        auditLogService.log(adminId, "AUDIT_CLOSED", "AuditID:" + auditId);

        return toAuditResponse(audit);
    }

    @Override @Transactional(readOnly = true)
    public AuditResponse getAuditById(Long auditId) { return toAuditResponse(findAuditOrThrow(auditId)); }

    @Override @Transactional(readOnly = true)
    public List<AuditResponse> getAuditsByAdmin(Long adminId) {
        return auditRepository.findByAdminId(adminId).stream().map(this::toAuditResponse).collect(Collectors.toList());
    }

    private void notify(Long userId, Long caseId, String message, NotificationCategory category) {
        try {
            NotificationRequest req = new NotificationRequest();
            req.setUserId(userId); req.setCaseId(caseId);
            req.setMessage(message); req.setCategory(category);
            notificationService.createNotification(req);
        } catch (Exception e) {
            log.warn("Compliance notification failed: {}", e.getMessage());
        }
    }

    private Audit findAuditOrThrow(Long auditId) {
        return auditRepository.findById(auditId)
                .orElseThrow(() -> new AuditNotFoundException("Audit not found: #" + auditId));
    }

    private ComplianceRecordResponse toComplianceResponse(ComplianceRecord r) {
        return ComplianceRecordResponse.builder()
                .complianceId(r.getComplianceId()).caseId(r.getCaseId())
                .type(r.getType()).result(r.getResult())
                .date(r.getDate()).notes(r.getNotes()).build();
    }

    private AuditResponse toAuditResponse(Audit a) {
        return AuditResponse.builder()
                .auditId(a.getAuditId()).adminId(a.getAdminId())
                .scope(a.getScope()).findings(a.getFindings())
                .date(a.getDate()).status(a.getStatus()).build();
    }
}
