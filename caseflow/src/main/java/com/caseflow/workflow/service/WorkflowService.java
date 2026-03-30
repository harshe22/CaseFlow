package com.caseflow.workflow.service;

import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.notifications.dto.NotificationRequest;
import com.caseflow.notifications.enums.NotificationCategory;
import com.caseflow.notifications.service.NotificationService;
import com.caseflow.workflow.dto.ManualStageRequest;
import com.caseflow.workflow.dto.SLARecordResponse;
import com.caseflow.workflow.dto.WorkflowStageResponse;
import com.caseflow.workflow.entity.SLARecord;
import com.caseflow.workflow.entity.WorkflowStage;
import com.caseflow.workflow.exception.InvalidWorkflowOperationException;
import com.caseflow.workflow.exception.WorkflowNotFoundException;
import com.caseflow.workflow.repository.SLARecordRepository;
import com.caseflow.workflow.repository.WorkflowStageRepository;
import com.caseflow.workflow.util.StageDefinition;
import com.caseflow.workflow.util.StageTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowService {

    private final WorkflowStageRepository workflowStageRepository;
    private final SLARecordRepository slaRecordRepository;
    private final CaseRepository caseRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public void initLifecycle(Long caseId, String mode, String caseType,
                              List<ManualStageRequest> manualStages) {
        var caseObj = caseRepository.findById(caseId)
                .orElseThrow(() -> new WorkflowNotFoundException("Case not found: " + caseId));

        caseObj.setCase_type(caseType);
        caseRepository.save(caseObj);

        if ("manual".equalsIgnoreCase(mode)) {
            if (manualStages == null || manualStages.isEmpty()) {
                throw new InvalidWorkflowOperationException("Manual mode requires stages list");
            }
            initManualStages(caseId, manualStages);
        } else {
            List<StageDefinition> stages;
            if ("criminal".equalsIgnoreCase(caseType)) {
                stages = StageTemplate.getCriminalStage();
            } else if ("corporate".equalsIgnoreCase(caseType)) {
                stages = StageTemplate.getCorporateStage();
            } else {
                stages = StageTemplate.getCivilStage();
            }
            initFromTemplate(caseId, stages);
        }

        auditLogService.log(caseId, "LIFECYCLE_INITIALIZED",
                "Case:" + caseId + " Mode:" + mode + " Type:" + caseType);

        log.info("Lifecycle initialized for Case: {} Mode: {} Type: {}", caseId, mode, caseType);
    }

    private void initFromTemplate(Long caseId, List<StageDefinition> stages) {
        List<WorkflowStage> toSave = new ArrayList<>();
        for (StageDefinition stg : stages) {
            WorkflowStage stage = new WorkflowStage();
            stage.setCaseId(caseId);
            stage.setSequenceNumber(stg.getSeqNum());
            stage.setRoleResponsible(stg.getRole().toUpperCase());
            stage.setSlaDays(stg.getSlaDays());
            stage.setStageName(stg.getStage_name());
            stage.setStartedAt(LocalDateTime.now());
            stage.setActive(stg.getSeqNum() == 1);
            toSave.add(stage);
        }
        workflowStageRepository.saveAll(toSave);
        workflowStageRepository.flush();

        WorkflowStage firstStage = workflowStageRepository
                .findByCaseIdAndSequenceNumber(caseId, 1)
                .orElseThrow(() -> new WorkflowNotFoundException("First stage not found after save"));

        SLARecord sla = SLARecord.builder()
                .caseId(caseId).stageId(firstStage.getStageId())
                .startDate(LocalDate.now()).endDate(null)
                .status(SLARecord.SLAStatus.ON_TIME)
                .slaDays(firstStage.getSlaDays()).breachNotified(false).build();
        slaRecordRepository.save(sla);
    }

    private void initManualStages(Long caseId, List<ManualStageRequest> manualStages) {
        List<WorkflowStage> toSave = new ArrayList<>();
        Set<Integer> seqSet = new HashSet<>();

        for (ManualStageRequest m : manualStages) {
            int sqn = m.getSequenceNumber();
            String rn = m.getRoleResponsible();
            int days = m.getSlaDays();
            String nm = m.getStageName();

            if (sqn <= 0) throw new IllegalArgumentException("Sequence number must be >= 1");
            if (!seqSet.add(sqn)) throw new IllegalArgumentException("Duplicate sequence number: " + sqn);
            if (days <= 0) throw new IllegalArgumentException("SLA days must be >= 1");

            WorkflowStage stage = new WorkflowStage();
            stage.setCaseId(caseId);
            stage.setSequenceNumber(sqn);
            stage.setRoleResponsible(rn.toUpperCase());
            stage.setSlaDays(days);
            stage.setStageName(nm);
            stage.setStartedAt(LocalDateTime.now());
            stage.setActive(sqn == 1);
            toSave.add(stage);
        }

        toSave.sort(Comparator.comparingInt(WorkflowStage::getSequenceNumber));
        workflowStageRepository.saveAll(toSave);
        workflowStageRepository.flush();

        WorkflowStage firstStage = workflowStageRepository
                .findByCaseIdAndSequenceNumber(caseId, 1)
                .orElseThrow(() -> new WorkflowNotFoundException("First stage not found after save"));

        SLARecord sla = SLARecord.builder()
                .caseId(caseId).stageId(firstStage.getStageId())
                .startDate(LocalDate.now()).endDate(null)
                .status(SLARecord.SLAStatus.ON_TIME)
                .slaDays(firstStage.getSlaDays()).breachNotified(false).build();
        slaRecordRepository.save(sla);
    }

    public void advanceWorkflow(Long caseId) {
        WorkflowStage currentStage = workflowStageRepository
                .findByCaseIdAndActiveTrue(caseId).orElse(null);

        if (currentStage == null) {
            log.warn("No active workflow stage found for case: {}", caseId);
            return;
        }

        currentStage.setActive(false);
        currentStage.setCompletedAt(LocalDateTime.now());
        workflowStageRepository.save(currentStage);

        SLARecord currentSla = slaRecordRepository.findByStageId(currentStage.getStageId()).orElse(null);
        if (currentSla != null) {
            currentSla.setEndDate(LocalDate.now());
            long daysElapsed = ChronoUnit.DAYS.between(currentSla.getStartDate(), LocalDate.now());
            if (currentSla.getStatus() != SLARecord.SLAStatus.BREACHED) {
                currentSla.setStatus(daysElapsed <= currentSla.getSlaDays()
                        ? SLARecord.SLAStatus.ON_TIME : SLARecord.SLAStatus.BREACHED);
            }
            slaRecordRepository.save(currentSla);
        }

        int nextSeq = currentStage.getSequenceNumber() + 1;

        Optional<WorkflowStage> existingNext = workflowStageRepository
                .findByCaseIdAndSequenceNumber(caseId, nextSeq);

        if (existingNext.isPresent()) {
            WorkflowStage next = existingNext.get();
            next.setActive(true);
            next.setStartedAt(LocalDateTime.now());
            workflowStageRepository.save(next);

            SLARecord newSla = SLARecord.builder()
                    .caseId(caseId).stageId(next.getStageId())
                    .startDate(LocalDate.now()).endDate(null)
                    .status(SLARecord.SLAStatus.ON_TIME)
                    .slaDays(next.getSlaDays()).breachNotified(false).build();
            slaRecordRepository.save(newSla);

        } else {
            log.info("Workflow completed for Case: {}", caseId);
            auditLogService.log(caseId, "WORKFLOW_COMPLETED", "Case:" + caseId + " AllStagesCompleted");
            return;
        }

        auditLogService.log(caseId, "WORKFLOW_ADVANCED",
                "Case:" + caseId + " From:Stage" + currentStage.getSequenceNumber() + " To:Stage" + nextSeq);
        log.info("Workflow advanced for Case: {} → Stage {}", caseId, nextSeq);
    }

    public List<Map<String, Object>> viewLifecycle(Long caseId) {
        String sql = """
            SELECT ws.sequence_number,
                   ws.stage_name,
                   ws.role_responsible,
                   ws.sla_days,
                   sr.start_date,
                   sr.end_date,
                   sr.status
            FROM workflow_stages ws
            LEFT JOIN sla_records sr ON ws.stage_id = sr.stage_id
            WHERE ws.case_id = ?
            ORDER BY ws.sequence_number
            """;
        return jdbcTemplate.queryForList(sql, caseId);
    }

    public void checkSLABreaches() {
        log.info("Running daily SLA breach check...");
        int breachCount = detectAndNotifyBreaches();
        log.info("SLA breach check completed. New breaches: {}", breachCount);
    }

    public String runManualSLACheck() {
        List<SLARecord> allActive = slaRecordRepository.findAll()
                .stream().filter(s -> s.getEndDate() == null).toList();
        int breachCount = detectAndNotifyBreaches();
        return "SLA check completed. Breaches found: " + breachCount
                + " out of " + allActive.size() + " active records.";
    }

    private int detectAndNotifyBreaches() {
        List<SLARecord> allActive = slaRecordRepository.findAll()
                .stream().filter(s -> s.getEndDate() == null).toList();
        int breachCount = 0;
        for (SLARecord sla : allActive) {
            long daysElapsed = ChronoUnit.DAYS.between(sla.getStartDate(), LocalDate.now());
            if (daysElapsed > sla.getSlaDays() && sla.getStatus() != SLARecord.SLAStatus.BREACHED) {
                sla.setStatus(SLARecord.SLAStatus.BREACHED);
                sla.setBreachNotified(true);
                slaRecordRepository.save(sla);

                auditLogService.log(sla.getCaseId(), "SLA_BREACHED",
                        "Case:" + sla.getCaseId() + " Stage:" + sla.getStageId()
                                + " DaysElapsed:" + daysElapsed + " SLADays:" + sla.getSlaDays());

                log.warn("SLA BREACHED — Case: {} Stage: {} Days: {}/{}", sla.getCaseId(),
                        sla.getStageId(), daysElapsed, sla.getSlaDays());

                notifySLABreach(sla.getCaseId(), sla.getStageId(), daysElapsed, sla.getSlaDays());
                breachCount++;
            }
        }
        return breachCount;
    }

    private void notifySLABreach(Long caseId, Long stageId, long daysElapsed, int slaDays) {
        try {
            NotificationRequest req = new NotificationRequest();
            req.setUserId(1L);
            req.setCaseId(caseId);
            req.setMessage("SLA BREACH: Case #" + caseId + " Stage #" + stageId
                    + " has exceeded SLA by " + (daysElapsed - slaDays) + " day(s).");
            req.setCategory(NotificationCategory.CASE);
            notificationService.createNotification(req);
        } catch (Exception e) {
            log.warn("Failed to send SLA breach notification for caseId={}: {}", caseId, e.getMessage());
        }
    }

    public List<WorkflowStageResponse> getStagesByCaseId(Long caseId) {
        return workflowStageRepository.findByCaseIdOrderBySequenceNumber(caseId)
                .stream().map(this::mapToStageResponse).toList();
    }

    public WorkflowStageResponse getCurrentStage(Long caseId) {
        WorkflowStage stage = workflowStageRepository.findByCaseIdAndActiveTrue(caseId)
                .orElseThrow(() -> new WorkflowNotFoundException("No active stage found for case: " + caseId));
        return mapToStageResponse(stage);
    }

    public List<SLARecordResponse> getSLARecordsByCaseId(Long caseId) {
        return slaRecordRepository.findByCaseId(caseId).stream().map(this::mapToSLAResponse).toList();
    }

    public List<SLARecordResponse> getAllBreachedSLAs() {
        return slaRecordRepository.findByStatus(SLARecord.SLAStatus.BREACHED)
                .stream().map(this::mapToSLAResponse).toList();
    }

    public List<SLARecordResponse> getAllActiveSLAs() {
        return slaRecordRepository.findAll().stream()
                .filter(s -> s.getEndDate() == null).map(this::mapToSLAResponse).toList();
    }

    private WorkflowStageResponse mapToStageResponse(WorkflowStage s) {
        WorkflowStageResponse res = new WorkflowStageResponse();
        res.setStageId(s.getStageId()); res.setCaseId(s.getCaseId());
        res.setSequenceNumber(s.getSequenceNumber()); res.setRoleResponsible(s.getRoleResponsible());
        res.setSlaDays(s.getSlaDays()); res.setStageName(s.getStageName());
        res.setStartedAt(s.getStartedAt()); res.setCompletedAt(s.getCompletedAt());
        res.setActive(s.getActive());
        return res;
    }

    private SLARecordResponse mapToSLAResponse(SLARecord s) {
        SLARecordResponse res = new SLARecordResponse();
        res.setSlaRecordId(s.getSlaRecordId()); res.setCaseId(s.getCaseId());
        res.setStageId(s.getStageId()); res.setStartDate(s.getStartDate());
        res.setEndDate(s.getEndDate()); res.setStatus(s.getStatus());
        res.setSlaDays(s.getSlaDays()); res.setBreachNotified(s.getBreachNotified());
        LocalDate end = s.getEndDate() != null ? s.getEndDate() : LocalDate.now();
        long elapsed = ChronoUnit.DAYS.between(s.getStartDate(), end);
        res.setDaysElapsed(elapsed); res.setDaysRemaining(s.getSlaDays() - elapsed);
        return res;
    }
}