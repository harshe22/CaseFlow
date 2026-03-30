package com.caseflow.cases.controller;

import com.caseflow.cases.dto.*;
import com.caseflow.cases.entity.Case;
import com.caseflow.cases.service.CaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cases")
@RequiredArgsConstructor
@Tag(name = "3. Case Filing & Documentation (4.2)",
     description = "Module 4.2 — File cases, upload documents, verify/reject documents, update case status")
@SecurityRequirement(name = "bearerAuth")
public class CaseController {

    private final CaseService caseService;

    @PostMapping("/file")
    @PreAuthorize("hasAnyRole('LITIGANT','LAWYER','ADMIN')")
    @Operation(summary = "File a new case")
    public ResponseEntity<CaseResponse> fileCase(@Valid @RequestBody CaseRequest request) {
        return ResponseEntity.ok(caseService.fileCase(request));
    }

    @PostMapping("/documents/upload")
    @PreAuthorize("hasAnyRole('LITIGANT','LAWYER','ADMIN')")
    @Operation(summary = "Upload a document to a case")
    public ResponseEntity<DocumentResponse> uploadDocument(@Valid @RequestBody DocumentRequest request) {
        return ResponseEntity.ok(caseService.uploadDocument(request));
    }

    @PatchMapping("/documents/{documentId}/verify")
    @PreAuthorize("hasAnyRole('CLERK','ADMIN')")
    @Operation(summary = "Verify or reject a document")
    public ResponseEntity<DocumentResponse> verifyDocument(
            @PathVariable Long documentId,
            @Valid @RequestBody VerificationRequest request) {
        return ResponseEntity.ok(caseService.verifyDocument(documentId, request));
    }

    @PatchMapping("/{caseId}/status")
    @PreAuthorize("hasAnyRole('CLERK','ADMIN')")
    @Operation(summary = "Manually update case status")
    public ResponseEntity<CaseResponse> updateCaseStatus(
            @PathVariable Long caseId,
            @RequestParam Case.CaseStatus newStatus,
            @RequestParam Long updatedBy) {
        return ResponseEntity.ok(caseService.updateCaseStatus(caseId, newStatus, updatedBy));
    }

    @GetMapping("/{caseId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Get case details by ID")
    public ResponseEntity<CaseResponse> getCaseById(@PathVariable Long caseId) {
        return ResponseEntity.ok(caseService.getCaseById(caseId));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(summary = "Get all cases in the system")
    public ResponseEntity<List<CaseResponse>> getAllCases() {
        return ResponseEntity.ok(caseService.getAllCases());
    }

    @GetMapping("/litigant/{litigantId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','LITIGANT')")
    @Operation(summary = "Get all cases filed by a litigant")
    public ResponseEntity<List<CaseResponse>> getCasesByLitigant(@PathVariable Long litigantId) {
        return ResponseEntity.ok(caseService.getCasesByLitigant(litigantId));
    }

    @GetMapping("/lawyer/{lawyerId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','LAWYER')")
    @Operation(summary = "Get all cases handled by a lawyer")
    public ResponseEntity<List<CaseResponse>> getCasesByLawyer(@PathVariable Long lawyerId) {
        return ResponseEntity.ok(caseService.getCasesByLawyer(lawyerId));
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(summary = "Get cases filtered by status")
    public ResponseEntity<List<CaseResponse>> getCasesByStatus(@PathVariable Case.CaseStatus status) {
        return ResponseEntity.ok(caseService.getCasesByStatus(status));
    }

    @GetMapping("/{caseId}/documents")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Get all documents for a case")
    public ResponseEntity<List<DocumentResponse>> getDocumentsByCaseId(@PathVariable Long caseId) {
        return ResponseEntity.ok(caseService.getDocumentsByCaseId(caseId));
    }

    @GetMapping("/documents/pending")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(summary = "Get all documents awaiting verification")
    public ResponseEntity<List<DocumentResponse>> getPendingDocuments() {
        return ResponseEntity.ok(caseService.getPendingDocuments());
    }

    @GetMapping("/documents/{documentId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Get a specific document by ID")
    public ResponseEntity<DocumentResponse> getDocumentById(@PathVariable Long documentId) {
        return ResponseEntity.ok(caseService.getDocumentById(documentId));
    }
}
