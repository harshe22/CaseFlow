package com.caseflow.compliance.controller;

import com.caseflow.compliance.dto.*;
import com.caseflow.compliance.service.ComplianceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "7. Compliance & Audit (4.6)",
     description = "Module 4.6 — Compliance checks and audit management. " +
     "Compliance Types: DOCUMENT (document verification), PROCESS (workflow compliance). " +
     "Results: PASS, FAIL. Audit Status Flow: OPEN → CLOSED. " +
     "Workflow: 1) Run Compliance Check, 2) Create Audit (OPEN), 3) Update Findings, 4) Close Audit (CLOSED)")
@SecurityRequirement(name = "bearerAuth")
public class ComplianceController {

    private final ComplianceService complianceService;

    @PostMapping("/api/compliance/check")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(
        summary = "Run compliance check on cases (Workflow Step 1)",
        description = "Performs automated compliance verification on specified cases. " +
        "This is the first step in the compliance workflow. " +
        "Checks two types: DOCUMENT (all required documents present and verified), " +
        "PROCESS (correct workflow stages followed within SLA). " +
        "Results: PASS (compliant) or FAIL (non-compliant). " +
        "Required roles: ADMIN or CLERK. " +
        "Creates compliance records for audit trail."
    )
    public ResponseEntity<List<ComplianceRecordResponse>> runComplianceCheck(
            @Valid @RequestBody ComplianceCheckRequest request) {
        List<ComplianceRecordResponse> results = complianceService.runComplianceCheck(request);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/api/compliance/case/{caseId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(
        summary = "Get all compliance records for a case",
        description = "Retrieves the complete compliance history for a specific case. " +
        "Shows all compliance checks performed with their results. " +
        "Compliance types: DOCUMENT (document verification), PROCESS (workflow compliance). " +
        "Results: PASS (compliant) or FAIL (non-compliant). " +
        "Useful for case analysis and compliance tracking."
    )
    public ResponseEntity<List<ComplianceRecordResponse>> getByCase(@PathVariable Long caseId) {
        return ResponseEntity.ok(complianceService.getComplianceRecordsByCase(caseId));
    }

    @PostMapping("/api/audits")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(
        summary = "Create a new audit record (Workflow Step 2)",
        description = "Creates a new audit investigation based on compliance check results or manual triggers. " +
        "This is the second step in the audit workflow. " +
        "Audit status will be set to OPEN. " +
        "Required roles: ADMIN or CLERK. " +
        "Audit scope defines the investigation area. " +
        "Workflow: OPEN → (add findings) → CLOSED"
    )
    public ResponseEntity<AuditResponse> createAudit(@Valid @RequestBody AuditRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(complianceService.createAudit(request));
    }

    @GetMapping("/api/audits/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(
        summary = "Get audit record by ID",
        description = "Retrieves detailed information about a specific audit including its current status. " +
        "Status values: OPEN (active investigation), CLOSED (completed audit). " +
        "Shows audit scope, findings, and completion status. " +
        "Use this to track audit progress and review findings."
    )
    public ResponseEntity<AuditResponse> getAudit(@PathVariable Long id) {
        return ResponseEntity.ok(complianceService.getAuditById(id));
    }

    @PatchMapping("/api/audits/{id}/findings")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(
        summary = "Update findings for an open audit (Workflow Step 3)",
        description = "Adds or updates investigation findings for an active audit. " +
        "This is the third step in the audit workflow. " +
        "Can only be performed on audits with OPEN status. " +
        "Required roles: ADMIN or CLERK. " +
        "Findings document the audit investigation results and conclusions. " +
        "Workflow: OPEN → (add findings) → CLOSED"
    )
    public ResponseEntity<AuditResponse> updateFindings(
            @PathVariable Long id,
            @RequestBody String findings) {
        return ResponseEntity.ok(complianceService.updateFindings(id, findings));
    }

    @PatchMapping("/api/audits/{id}/close")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(
        summary = "Close an audit (Workflow Step 4)",
        description = "Finalizes an audit investigation by changing its status from OPEN to CLOSED. " +
        "This is the final step in the audit workflow. " +
        "Can only be performed on audits with OPEN status that have findings documented. " +
        "Required roles: ADMIN or CLERK. " +
        "Closing an audit marks the investigation as complete. " +
        "Workflow: OPEN → (add findings) → CLOSED"
    )
    public ResponseEntity<AuditResponse> closeAudit(
            @PathVariable Long id,
            @RequestParam Long adminId) {
        return ResponseEntity.ok(complianceService.closeAudit(id, adminId));
    }

    @GetMapping("/api/audits/admin/{adminId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(
        summary = "Get all audits created by an admin",
        description = "Retrieves all audit records created by a specific administrator or clerk. " +
        "Shows audit history with statuses: OPEN (active) or CLOSED (completed). " +
        "Useful for tracking an individual's audit workload and performance. " +
        "Admins can view their own audits, while clerks can view any admin's audits."
    )
    public ResponseEntity<List<AuditResponse>> getAuditsByAdmin(@PathVariable Long adminId) {
        return ResponseEntity.ok(complianceService.getAuditsByAdmin(adminId));
    }
}
