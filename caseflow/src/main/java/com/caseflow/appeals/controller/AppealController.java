package com.caseflow.appeals.controller;

import com.caseflow.appeals.dto.*;
import com.caseflow.appeals.entity.Appeal.AppealStatus;
import com.caseflow.appeals.service.AppealService;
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
@RequestMapping("/api/appeals")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "6. Appeal & Review (4.5)",
     description = "Module 4.5 — Appeal filing, review assignment, decisions, and review history. " +
     "Appeal Status Flow: SUBMITTED → REVIEWED → DECIDED. " +
     "Review Outcomes: APPEAL_UPHELD, APPEAL_DISMISSED, PARTIALLY_UPHELD, REMANDED, RETRIAL_ORDERED. " +
     "Workflow Steps: 1) File Appeal (SUBMITTED), 2) Assign Judge (REVIEWED), 3) Issue Decision (DECIDED)")
@SecurityRequirement(name = "bearerAuth")
public class AppealController {

    private final AppealService appealService;

    @PostMapping
    @PreAuthorize("hasAnyRole('LITIGANT','LAWYER','ADMIN')")
    @Operation(
        summary = "File a new appeal (Workflow Step 1)",
        description = "Creates a new appeal request against a closed case. " +
        "This is the first step in the appeal workflow. " +
        "Appeal status will be set to SUBMITTED. " +
        "Required roles: LITIGANT, LAWYER, or ADMIN. " +
        "Workflow: SUBMITTED → REVIEWED → DECIDED"
    )
    public ResponseEntity<AppealResponse> fileAppeal(@Valid @RequestBody AppealRequest request) {
        AppealResponse response = appealService.fileAppeal(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(
        summary = "Get a specific appeal by ID",
        description = "Retrieves detailed information about a specific appeal including its current status. " +
        "Status values: SUBMITTED (newly filed), REVIEWED (assigned to judge), DECIDED (final decision issued). " +
        "Use this endpoint to check appeal progress in the workflow."
    )
    public ResponseEntity<AppealResponse> getAppeal(@PathVariable Long id) {
        return ResponseEntity.ok(appealService.getAppealById(id));
    }

    @GetMapping("/case/{caseId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(
        summary = "Get all appeals for a case",
        description = "Retrieves all appeals filed against a specific case, showing the complete appeal history. " +
        "Returns appeals in various statuses: SUBMITTED, REVIEWED, or DECIDED. " +
        "Useful for tracking all appeal attempts on a single case."
    )
    public ResponseEntity<List<AppealResponse>> getAppealsByCase(@PathVariable Long caseId) {
        return ResponseEntity.ok(appealService.getAppealsByCase(caseId));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','LITIGANT','LAWYER')")
    @Operation(
        summary = "Get all appeals filed by a specific user",
        description = "Retrieves all appeals submitted by a particular user (litigant or lawyer). " +
        "Shows appeal history with statuses: SUBMITTED, REVIEWED, or DECIDED. " +
        "Litigants can view their own appeals, while admins and clerks can view any user's appeals."
    )
    public ResponseEntity<List<AppealResponse>> getAppealsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(appealService.getAppealsByUser(userId));
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(
        summary = "Get all appeals filtered by status",
        description = "Retrieves appeals filtered by their current workflow status. " +
        "Valid status values: SUBMITTED (newly filed appeals awaiting review), " +
        "REVIEWED (appeals assigned to judges for decision), DECIDED (appeals with final outcomes). " +
        "Useful for workflow management and case load balancing."
    )
    public ResponseEntity<List<AppealResponse>> getAppealsByStatus(@PathVariable AppealStatus status) {
        return ResponseEntity.ok(appealService.getAppealsByStatus(status));
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('JUDGE','ADMIN','CLERK')")
    @Operation(
        summary = "Open an appeal for review (Workflow Step 2)",
        description = "Initiates the review process by assigning a judge to the appeal. " +
        "This is the second step in the appeal workflow. " +
        "Transitions appeal status from SUBMITTED to REVIEWED. " +
        "Creates a new Review record with the judge assignment. " +
        "Required roles: JUDGE, ADMIN, or CLERK. " +
        "Workflow: SUBMITTED → REVIEWED → DECIDED"
    )
    public ResponseEntity<ReviewResponse> openForReview(
            @PathVariable Long id,
            @RequestParam Long judgeId) {
        return ResponseEntity.ok(appealService.openForReview(id, judgeId));
    }

    @GetMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(
        summary = "Get the review record for an appeal",
        description = "Retrieves the review details associated with an appeal, including the assigned judge, review date, and outcome. " +
        "Shows the current state of the appeal review process. " +
        "Outcome values (when decided): APPEAL_UPHELD, APPEAL_DISMISSED, PARTIALLY_UPHELD, REMANDED, RETRIAL_ORDERED. " +
        "Use this to track appeal progress after REVIEWED status."
    )
    public ResponseEntity<ReviewResponse> getReviewByAppeal(@PathVariable Long id) {
        return ResponseEntity.ok(appealService.getReviewByAppeal(id));
    }

    @PostMapping("/{id}/decide")
    @PreAuthorize("hasAnyRole('JUDGE','ADMIN')")
    @Operation(
        summary = "Issue final decision on a reviewed appeal (Workflow Step 3)",
        description = "Finalizes the appeal review with a decision outcome. " +
        "This is the final step in the appeal workflow. " +
        "Transitions appeal status from REVIEWED to DECIDED. " +
        "Required roles: JUDGE or ADMIN. " +
        "Outcome values: APPEAL_UPHELD (reverses lower court), APPEAL_DISMISSED (denies appeal), " +
        "PARTIALLY_UPHELD (partial reversal), REMANDED (back to lower court), RETRIAL_ORDERED (new trial). " +
        "Workflow: SUBMITTED → REVIEWED → DECIDED"
    )
    public ResponseEntity<ReviewResponse> issueDecision(
            @PathVariable Long id,
            @RequestParam Long judgeId,
            @Valid @RequestBody DecisionRequest request) {
        return ResponseEntity.ok(appealService.issueDecision(id, judgeId, request));
    }

    @GetMapping("/reviews/case/{caseId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(
        summary = "Get all reviews for a case",
        description = "Retrieves all review records associated with a specific case, including appeal decisions and outcomes. " +
        "Shows the complete review history for a case. " +
        "Outcome values: APPEAL_UPHELD, APPEAL_DISMISSED, PARTIALLY_UPHELD, REMANDED, RETRIAL_ORDERED. " +
        "Useful for case analysis and tracking judicial decisions."
    )
    public ResponseEntity<List<ReviewResponse>> getReviewsByCase(@PathVariable Long caseId) {
        return ResponseEntity.ok(appealService.getReviewsByCase(caseId));
    }

    @GetMapping("/reviews/judge/{judgeId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(
        summary = "Get all reviews assigned to a judge",
        description = "Retrieves all review assignments for a specific judge, useful for judges to track their appeal review workload. " +
        "Shows all appeals assigned to the judge with their current outcomes. " +
        "Outcome values: APPEAL_UPHELD, APPEAL_DISMISSED, PARTIALLY_UPHELD, REMANDED, RETRIAL_ORDERED. " +
        "Judges can only view their own reviews, while admins and clerks can view any judge's reviews."
    )
    public ResponseEntity<List<ReviewResponse>> getReviewsByJudge(@PathVariable Long judgeId) {
        return ResponseEntity.ok(appealService.getReviewsByJudge(judgeId));
    }

    @PatchMapping("/reviews/{reviewId}/outcome")
    @PreAuthorize("hasAnyRole('JUDGE','ADMIN')")
    @Operation(
        summary = "Update the outcome of an existing review",
        description = "Modifies the outcome of a review decision. Used to correct or update previous decisions. " +
        "Required roles: JUDGE or ADMIN. " +
        "Valid outcome values: APPEAL_UPHELD (reverses lower court), APPEAL_DISMISSED (denies appeal), " +
        "PARTIALLY_UPHELD (partial reversal), REMANDED (back to lower court), RETRIAL_ORDERED (new trial). " +
        "Only the assigned judge or an admin can update the outcome."
    )
    public ResponseEntity<ReviewResponse> updateReviewOutcome(
            @PathVariable Long reviewId,
            @Valid @RequestBody UpdateOutcomeRequest request) {
        return ResponseEntity.ok(appealService.updateReviewOutcome(reviewId, request.getOutcome()));
    }
}
