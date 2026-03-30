package com.caseflow.compliance.service;

import com.caseflow.compliance.dto.*;
import com.caseflow.compliance.entity.Audit;
import com.caseflow.compliance.exception.AuditNotFoundException;
import com.caseflow.compliance.exception.InvalidComplianceOperationException;
import com.caseflow.compliance.repository.AuditRepository;
import com.caseflow.compliance.repository.ComplianceRecordRepository;
import com.caseflow.compliance.service.impl.ComplianceServiceImpl;
import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.cases.repository.DocumentRepository;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.notifications.service.NotificationService;
import com.caseflow.workflow.repository.SLARecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ComplianceServiceTest {

    @Mock private ComplianceRecordRepository complianceRecordRepository;
    @Mock private AuditRepository auditRepository;
    @Mock private CaseRepository caseRepository;
    @Mock private DocumentRepository documentRepository;
    @Mock private SLARecordRepository slaRecordRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;

    @InjectMocks private ComplianceServiceImpl complianceService;

    @Test
    void createAudit_success() {
        AuditRequest request = new AuditRequest();
        request.setAdminId(1L); request.setScope("Court A");

        Audit audit = Audit.builder().auditId(1L).adminId(1L).scope("Court A")
                .date(LocalDate.now()).status(Audit.AuditStatus.OPEN).build();

        when(auditRepository.save(any())).thenReturn(audit);

        AuditResponse response = complianceService.createAudit(request);
        assertNotNull(response);
        assertEquals(1L, response.getAuditId());
    }

    @Test
    void getAuditById_notFound_throws() {
        when(auditRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(AuditNotFoundException.class, () -> complianceService.getAuditById(99L));
    }

    @Test
    void updateFindings_closedAudit_throws() {
        Audit audit = Audit.builder().auditId(1L).status(Audit.AuditStatus.CLOSED).build();
        when(auditRepository.findById(1L)).thenReturn(Optional.of(audit));
        assertThrows(InvalidComplianceOperationException.class,
                () -> complianceService.updateFindings(1L, "New findings"));
    }
}
