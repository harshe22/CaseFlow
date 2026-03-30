package com.caseflow.hearing.controller;

import com.caseflow.hearing.dto.*;
import com.caseflow.hearing.entity.Hearing;
import com.caseflow.hearing.service.HearingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/hearings")
@RequiredArgsConstructor
@Tag(name = "4. Hearing & Scheduling (4.3)",
     description = "Module 4.3 — Manage judge calendar, schedule hearings, reschedule, and complete hearings")
@SecurityRequirement(name = "bearerAuth")
public class HearingController {

    private final HearingService hearingService;

    @PostMapping("/schedule/slots")
    @PreAuthorize("hasAnyRole('CLERK','ADMIN')")
    @Operation(summary = "Add an availability slot to a judge's calendar")
    public ResponseEntity<ScheduleResponse> addSlot(@Valid @RequestBody ScheduleRequest request) {
        return ResponseEntity.ok(hearingService.addScheduleSlot(request));
    }

    @GetMapping("/schedule/judge/{judgeId}/available")
    @PreAuthorize("hasAnyRole('CLERK','ADMIN','JUDGE')")
    @Operation(summary = "Get all available slots for a judge")
    public ResponseEntity<List<ScheduleResponse>> getAvailableSlots(@PathVariable Long judgeId) {
        return ResponseEntity.ok(hearingService.getAvailableSlotsByJudge(judgeId));
    }

    @GetMapping("/schedule/judge/{judgeId}/date/{date}")
    @PreAuthorize("hasAnyRole('CLERK','ADMIN','JUDGE')")
    @Operation(summary = "Get all slots for a judge on a specific date")
    public ResponseEntity<List<ScheduleResponse>> getSlotsByDate(
            @PathVariable Long judgeId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(hearingService.getSlotsByJudgeAndDate(judgeId, date));
    }

    @GetMapping("/schedule/judge/{judgeId}/all")
    @PreAuthorize("hasAnyRole('CLERK','ADMIN','JUDGE')")
    @Operation(summary = "Get all calendar slots for a judge")
    public ResponseEntity<List<ScheduleResponse>> getAllSlots(@PathVariable Long judgeId) {
        return ResponseEntity.ok(hearingService.getAllSlotsByJudge(judgeId));
    }

    @PostMapping("/schedule")
    @PreAuthorize("hasAnyRole('CLERK','ADMIN')")
    @Operation(summary = "Schedule a hearing for an active case")
    public ResponseEntity<HearingResponse> scheduleHearing(@Valid @RequestBody HearingRequest request) {
        return ResponseEntity.ok(hearingService.scheduleHearing(request));
    }

    @PatchMapping("/{hearingId}/reschedule")
    @PreAuthorize("hasAnyRole('CLERK','ADMIN')")
    @Operation(summary = "Reschedule an existing hearing")
    public ResponseEntity<HearingResponse> rescheduleHearing(
            @PathVariable Long hearingId,
            @Valid @RequestBody RescheduleRequest request) {
        return ResponseEntity.ok(hearingService.rescheduleHearing(hearingId, request));
    }

    @PatchMapping("/{hearingId}/complete")
    @PreAuthorize("hasAnyRole('JUDGE','ADMIN')")
    @Operation(summary = "Mark a hearing as completed")
    public ResponseEntity<HearingResponse> completeHearing(
            @PathVariable Long hearingId,
            @Valid @RequestBody CompleteHearingRequest request) {
        return ResponseEntity.ok(hearingService.completeHearing(hearingId, request));
    }

    @GetMapping("/{hearingId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Get hearing details by ID")
    public ResponseEntity<HearingResponse> getHearingById(@PathVariable Long hearingId) {
        return ResponseEntity.ok(hearingService.getHearingById(hearingId));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(summary = "Get all hearings in the system")
    public ResponseEntity<List<HearingResponse>> getAllHearings() {
        return ResponseEntity.ok(hearingService.getAllHearings());
    }

    @GetMapping("/case/{caseId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Get all hearings for a case")
    public ResponseEntity<List<HearingResponse>> getHearingsByCase(@PathVariable Long caseId) {
        return ResponseEntity.ok(hearingService.getHearingsByCase(caseId));
    }

    @GetMapping("/judge/{judgeId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(summary = "Get all hearings assigned to a judge")
    public ResponseEntity<List<HearingResponse>> getHearingsByJudge(@PathVariable Long judgeId) {
        return ResponseEntity.ok(hearingService.getHearingsByJudge(judgeId));
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE')")
    @Operation(summary = "Get hearings filtered by status")
    public ResponseEntity<List<HearingResponse>> getHearingsByStatus(
            @PathVariable Hearing.HearingStatus status) {
        return ResponseEntity.ok(hearingService.getHearingsByStatus(status));
    }
}
