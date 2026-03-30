package com.caseflow.workflow.controller;

import com.caseflow.workflow.dto.LifecycleInitRequest;
import com.caseflow.workflow.dto.SLARecordResponse;
import com.caseflow.workflow.dto.WorkflowStageResponse;
import com.caseflow.workflow.service.WorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "5. Case Lifecycle & Workflow (4.4)",
     description = "Module 4.4 — Workflow stages, SLA tracking, lifecycle management, breach monitoring")
@SecurityRequirement(name = "bearerAuth")
public class WorkflowController {

    private final WorkflowService workflowService;

    @PostMapping("/api/workflow/lifecycle/{caseId}/initialize")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(summary = "Initialize workflow lifecycle for a case with case type")
    public ResponseEntity<Map<String, Object>> initLifecycle(
            @PathVariable Long caseId,
            @Valid @RequestBody(required = false) LifecycleInitRequest request) {
        if (request == null) request = new LifecycleInitRequest();
        workflowService.initLifecycle(
                caseId,
                request.getMode(),
                request.getCaseType(),
                request.getStages());
        return ResponseEntity.ok(Map.of(
                "message", "Lifecycle initialized for Case " + caseId,
                "mode", request.getMode(),
                "caseType", request.getCaseType()));
    }

    @GetMapping("/api/workflow/lifecycle/{caseId}/view")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(summary = "View lifecycle stages with SLA details for a case")
    public ResponseEntity<List<Map<String, Object>>> viewLifecycle(@PathVariable Long caseId) {
        List<Map<String, Object>> result = workflowService.viewLifecycle(caseId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/api/workflow/cases/{caseId}/stages")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(summary = "Get all workflow stages for a case")
    public ResponseEntity<List<WorkflowStageResponse>> getStagesByCase(@PathVariable Long caseId) {
        return ResponseEntity.ok(workflowService.getStagesByCaseId(caseId));
    }

    @GetMapping("/api/workflow/cases/{caseId}/stages/current")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(summary = "Get the currently active workflow stage for a case")
    public ResponseEntity<WorkflowStageResponse> getCurrentStage(@PathVariable Long caseId) {
        return ResponseEntity.ok(workflowService.getCurrentStage(caseId));
    }

    @PostMapping("/api/workflow/cases/{caseId}/advance")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(summary = "Advance workflow to the next stage")
    public ResponseEntity<Map<String, String>> advanceWorkflow(@PathVariable Long caseId) {
        workflowService.advanceWorkflow(caseId);
        return ResponseEntity.ok(Map.of("message", "Workflow advanced to next stage for Case: " + caseId));
    }

    @GetMapping("/api/workflow/cases/{caseId}/sla")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(summary = "Get all SLA records for a case")
    public ResponseEntity<List<SLARecordResponse>> getSLAByCase(@PathVariable Long caseId) {
        return ResponseEntity.ok(workflowService.getSLARecordsByCaseId(caseId));
    }

    @GetMapping("/api/workflow/sla/breached")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(summary = "Get all breached SLA records across all cases")
    public ResponseEntity<List<SLARecordResponse>> getAllBreached() {
        return ResponseEntity.ok(workflowService.getAllBreachedSLAs());
    }

    @GetMapping("/api/workflow/sla/active")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(summary = "Get all currently active SLA records")
    public ResponseEntity<List<SLARecordResponse>> getAllActive() {
        return ResponseEntity.ok(workflowService.getAllActiveSLAs());
    }

    @PostMapping("/api/workflow/sla/check")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(summary = "Manually trigger SLA breach check")
    public ResponseEntity<String> runSLACheck() {
        return ResponseEntity.ok(workflowService.runManualSLACheck());
    }
}
