package com.caseflow.workflow.service;

import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.notifications.service.NotificationService;
import com.caseflow.workflow.dto.WorkflowStageResponse;
import com.caseflow.workflow.entity.SLARecord;
import com.caseflow.workflow.entity.WorkflowStage;
import com.caseflow.workflow.repository.SLARecordRepository;
import com.caseflow.workflow.repository.WorkflowStageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowServiceTest {

    @Mock private WorkflowStageRepository workflowStageRepository;
    @Mock private SLARecordRepository slaRecordRepository;
    @Mock private CaseRepository caseRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;
    @Mock private JdbcTemplate jdbcTemplate;

    @InjectMocks private WorkflowService workflowService;

    @Test
    void getStagesByCaseId_returnsList() {
        WorkflowStage stage = WorkflowStage.builder().stageId(1L).caseId(1L)
                .sequenceNumber(1).roleResponsible("CLERK")
                .slaDays(7).stageName("Intake").startedAt(LocalDateTime.now()).active(true).build();

        when(workflowStageRepository.findByCaseIdOrderBySequenceNumber(1L)).thenReturn(List.of(stage));

        List<WorkflowStageResponse> result = workflowService.getStagesByCaseId(1L);
        assertEquals(1, result.size());
        assertEquals("Intake", result.get(0).getStageName());
    }

    @Test
    void getCurrentStage_notFound_throws() {
        when(workflowStageRepository.findByCaseIdAndActiveTrue(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> workflowService.getCurrentStage(99L));
    }

    @Test
    void getCurrentStage_success() {
        WorkflowStage stage = WorkflowStage.builder().stageId(1L).caseId(1L)
                .sequenceNumber(1).roleResponsible("CLERK")
                .slaDays(7).stageName("Intake").startedAt(LocalDateTime.now()).active(true).build();

        when(workflowStageRepository.findByCaseIdAndActiveTrue(1L)).thenReturn(Optional.of(stage));

        WorkflowStageResponse result = workflowService.getCurrentStage(1L);
        assertTrue(result.getActive());
    }

    @Test
    void getAllBreachedSLAs_returnsList() {
        when(slaRecordRepository.findByStatus(SLARecord.SLAStatus.BREACHED)).thenReturn(List.of());
        assertEquals(0, workflowService.getAllBreachedSLAs().size());
    }
}
