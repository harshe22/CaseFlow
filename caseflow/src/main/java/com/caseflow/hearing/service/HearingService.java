package com.caseflow.hearing.service;

import com.caseflow.cases.entity.Case;
import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.hearing.dto.*;
import com.caseflow.hearing.entity.Hearing;
import com.caseflow.hearing.entity.Schedule;
import com.caseflow.hearing.repository.HearingRepository;
import com.caseflow.hearing.repository.ScheduleRepository;
import com.caseflow.iam.entity.User;
import com.caseflow.iam.repository.UserRepository;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.notifications.dto.NotificationRequest;
import com.caseflow.notifications.enums.NotificationCategory;
import com.caseflow.notifications.service.NotificationService;
import com.caseflow.workflow.service.WorkflowService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HearingService {

    private final HearingRepository hearingRepository;
    private final ScheduleRepository scheduleRepository;
    private final CaseRepository caseRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final WorkflowService workflowService;
    public ScheduleResponse addScheduleSlot(ScheduleRequest request) {

        User judge = userRepository.findById(request.getJudgeId())
                .orElseThrow(() -> new RuntimeException("Judge not found: " + request.getJudgeId()));

        if (judge.getRole() != User.Role.JUDGE) {
            throw new RuntimeException("User " + request.getJudgeId() + " is not a JUDGE");
        }

        scheduleRepository.findByJudgeIdAndScheduleDateAndTimeSlot(
                request.getJudgeId(), request.getScheduleDate(), request.getTimeSlot())
                .ifPresent(s -> {
                    throw new RuntimeException("Slot already exists for this judge on "
                            + request.getScheduleDate() + " at " + request.getTimeSlot());
                });

        Schedule slot = Schedule.builder()
                .judgeId(request.getJudgeId())
                .scheduleDate(request.getScheduleDate())
                .timeSlot(request.getTimeSlot())
                .available(true)
                .hearingId(null)
                .build();

        return mapToScheduleResponse(scheduleRepository.save(slot));
    }

    public List<ScheduleResponse> getAvailableSlotsByJudge(Long judgeId) {
        return scheduleRepository.findByJudgeIdAndAvailable(judgeId, true)
                .stream().map(this::mapToScheduleResponse).toList();
    }

    public List<ScheduleResponse> getSlotsByJudgeAndDate(Long judgeId, LocalDate date) {
        return scheduleRepository.findByJudgeIdAndScheduleDate(judgeId, date)
                .stream().map(this::mapToScheduleResponse).toList();
    }

    public List<ScheduleResponse> getAllSlotsByJudge(Long judgeId) {
        return scheduleRepository.findByJudgeId(judgeId)
                .stream().map(this::mapToScheduleResponse).toList();
    }
    public HearingResponse scheduleHearing(HearingRequest request) {

        Case existingCase = caseRepository.findById(request.getCaseId())
                .orElseThrow(() -> new RuntimeException("Case not found: " + request.getCaseId()));

        if (existingCase.getStatus() != Case.CaseStatus.ACTIVE) {
            throw new RuntimeException("Cannot schedule hearing. Case " + request.getCaseId()
                    + " is not ACTIVE. Current status: " + existingCase.getStatus());
        }

        User judge = userRepository.findById(request.getJudgeId())
                .orElseThrow(() -> new RuntimeException("Judge not found: " + request.getJudgeId()));

        if (judge.getRole() != User.Role.JUDGE) {
            throw new RuntimeException("User " + request.getJudgeId() + " is not a JUDGE");
        }

        Schedule slot = scheduleRepository.findById(request.getScheduleId())
                .orElseThrow(() -> new RuntimeException("Schedule slot not found: " + request.getScheduleId()));

        if (!slot.getAvailable()) {
            throw new RuntimeException("Schedule slot " + request.getScheduleId() + " is already booked");
        }

        if (!slot.getJudgeId().equals(request.getJudgeId())) {
            throw new RuntimeException("Schedule slot does not belong to judge " + request.getJudgeId());
        }

        Hearing hearing = Hearing.builder()
                .caseId(request.getCaseId())
                .judgeId(request.getJudgeId())
                .hearingDate(request.getHearingDate())
                .hearingTime(request.getHearingTime())
                .status(Hearing.HearingStatus.SCHEDULED)
                .scheduledBy(request.getScheduledBy())
                .build();

        Hearing saved = hearingRepository.save(hearing);

        slot.setAvailable(false);
        slot.setHearingId(saved.getHearingId());
        scheduleRepository.save(slot);

        auditLogService.log(request.getScheduledBy(), "HEARING_SCHEDULED",
                "Hearing:" + saved.getHearingId() + " Case:" + request.getCaseId()
                + " Judge:" + request.getJudgeId());

        String msg = "Hearing scheduled for Case #" + request.getCaseId()
                + " on " + request.getHearingDate() + " at " + request.getHearingTime()
                + ". Judge: #" + request.getJudgeId();
        notify(existingCase.getLitigantId(), request.getCaseId(), msg, NotificationCategory.HEARING);
        if (existingCase.getLawyerId() != null) {
            notify(existingCase.getLawyerId(), request.getCaseId(), msg, NotificationCategory.HEARING);
        }
        notify(request.getJudgeId(), request.getCaseId(), msg, NotificationCategory.HEARING);

        return mapToHearingResponse(saved);
    }
    public HearingResponse rescheduleHearing(Long hearingId, RescheduleRequest request) {

        Hearing hearing = hearingRepository.findById(hearingId)
                .orElseThrow(() -> new RuntimeException("Hearing not found: " + hearingId));

        if (hearing.getStatus() == Hearing.HearingStatus.COMPLETED) {
            throw new RuntimeException("Cannot reschedule a COMPLETED hearing");
        }

        Schedule newSlot = scheduleRepository.findById(request.getNewScheduleId())
                .orElseThrow(() -> new RuntimeException(
                        "New schedule slot not found: " + request.getNewScheduleId()));

        if (!newSlot.getAvailable()) {
            throw new RuntimeException("New schedule slot " + request.getNewScheduleId() + " is already booked");
        }

        if (!newSlot.getJudgeId().equals(hearing.getJudgeId())) {
            throw new RuntimeException("New slot does not belong to the same judge");
        }

        scheduleRepository.findByHearingId(hearingId).ifPresent(oldSlot -> {
            oldSlot.setAvailable(true);
            oldSlot.setHearingId(null);
            scheduleRepository.save(oldSlot);
        });

        hearing.setHearingDate(request.getNewDate());
        hearing.setHearingTime(request.getNewTime());
        hearing.setStatus(Hearing.HearingStatus.RESCHEDULED);
        hearing.setRescheduleReason(request.getRescheduleReason());
        Hearing saved = hearingRepository.save(hearing);

        newSlot.setAvailable(false);
        newSlot.setHearingId(hearingId);
        scheduleRepository.save(newSlot);

        Case existingCase = caseRepository.findById(hearing.getCaseId())
                .orElseThrow(() -> new RuntimeException("Case not found: " + hearing.getCaseId()));
        existingCase.setStatus(Case.CaseStatus.ADJOURNED);
        caseRepository.save(existingCase);

        auditLogService.log(request.getClerkId(), "HEARING_RESCHEDULED",
                "Hearing:" + hearingId + " Case:" + hearing.getCaseId() + " NewDate:" + request.getNewDate());
        auditLogService.log(request.getClerkId(), "CASE_STATUS_UPDATED",
                "Case:" + hearing.getCaseId() + " From:ACTIVE To:ADJOURNED");

        String msg = "Hearing #" + hearingId + " for Case #" + hearing.getCaseId()
                + " has been rescheduled to " + request.getNewDate() + " at " + request.getNewTime()
                + ". Reason: " + request.getRescheduleReason();
        notify(existingCase.getLitigantId(), hearing.getCaseId(), msg, NotificationCategory.HEARING);
        if (existingCase.getLawyerId() != null) {
            notify(existingCase.getLawyerId(), hearing.getCaseId(), msg, NotificationCategory.HEARING);
        }
        notify(hearing.getJudgeId(), hearing.getCaseId(), msg, NotificationCategory.HEARING);

        return mapToHearingResponse(saved);
    }
    public HearingResponse completeHearing(Long hearingId, CompleteHearingRequest request) {

        Hearing hearing = hearingRepository.findById(hearingId)
                .orElseThrow(() -> new RuntimeException("Hearing not found: " + hearingId));

        if (hearing.getStatus() == Hearing.HearingStatus.COMPLETED) {
            throw new RuntimeException("Hearing " + hearingId + " is already COMPLETED");
        }

        if (!hearing.getJudgeId().equals(request.getJudgeId())) {
            throw new RuntimeException("Judge " + request.getJudgeId() + " is not assigned to this hearing");
        }

        hearing.setStatus(Hearing.HearingStatus.COMPLETED);
        hearing.setHearingNotes(request.getHearingNotes());
        Hearing saved = hearingRepository.save(hearing);

        scheduleRepository.findByHearingId(hearingId).ifPresent(slot -> {
            slot.setAvailable(true);
            slot.setHearingId(null);
            scheduleRepository.save(slot);
        });

        auditLogService.log(request.getJudgeId(), "HEARING_COMPLETED",
                "Hearing:" + hearingId + " Case:" + hearing.getCaseId());

        workflowService.advanceWorkflow(hearing.getCaseId());

        Case relatedCase = caseRepository.findById(hearing.getCaseId()).orElse(null);
        if (relatedCase != null) {
            String msg = "Hearing #" + hearingId + " for Case #" + hearing.getCaseId() + " has been COMPLETED.";
            notify(relatedCase.getLitigantId(), hearing.getCaseId(), msg, NotificationCategory.HEARING);
            if (relatedCase.getLawyerId() != null) {
                notify(relatedCase.getLawyerId(), hearing.getCaseId(), msg, NotificationCategory.HEARING);
            }
            notify(request.getJudgeId(), hearing.getCaseId(), msg, NotificationCategory.HEARING);
        }

        return mapToHearingResponse(saved);
    }
    private void notify(Long userId, Long caseId, String message, NotificationCategory category) {
        try {
            NotificationRequest req = new NotificationRequest();
            req.setUserId(userId);
            req.setCaseId(caseId);
            req.setMessage(message);
            req.setCategory(category);
            notificationService.createNotification(req);
        } catch (Exception e) {
        }
    }
    public HearingResponse getHearingById(Long hearingId) {
        Hearing h = hearingRepository.findById(hearingId)
                .orElseThrow(() -> new RuntimeException("Hearing not found: " + hearingId));
        return mapToHearingResponse(h);
    }

    public List<HearingResponse> getAllHearings() {
        return hearingRepository.findAll().stream().map(this::mapToHearingResponse).toList();
    }

    public List<HearingResponse> getHearingsByCase(Long caseId) {
        return hearingRepository.findByCaseId(caseId).stream().map(this::mapToHearingResponse).toList();
    }

    public List<HearingResponse> getHearingsByJudge(Long judgeId) {
        return hearingRepository.findByJudgeId(judgeId).stream().map(this::mapToHearingResponse).toList();
    }

    public List<HearingResponse> getHearingsByStatus(Hearing.HearingStatus status) {
        return hearingRepository.findByStatus(status).stream().map(this::mapToHearingResponse).toList();
    }
    private HearingResponse mapToHearingResponse(Hearing h) {
        HearingResponse res = new HearingResponse();
        res.setHearingId(h.getHearingId());
        res.setCaseId(h.getCaseId());
        res.setJudgeId(h.getJudgeId());
        res.setHearingDate(h.getHearingDate());
        res.setHearingTime(h.getHearingTime());
        res.setStatus(h.getStatus());
        res.setScheduledBy(h.getScheduledBy());
        res.setRescheduleReason(h.getRescheduleReason());
        res.setHearingNotes(h.getHearingNotes());
        return res;
    }

    private ScheduleResponse mapToScheduleResponse(Schedule s) {
        ScheduleResponse res = new ScheduleResponse();
        res.setScheduleId(s.getScheduleId());
        res.setJudgeId(s.getJudgeId());
        res.setScheduleDate(s.getScheduleDate());
        res.setTimeSlot(s.getTimeSlot());
        res.setAvailable(s.getAvailable());
        res.setHearingId(s.getHearingId());
        return res;
    }
}
