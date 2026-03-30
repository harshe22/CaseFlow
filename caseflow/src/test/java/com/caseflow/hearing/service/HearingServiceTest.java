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
import com.caseflow.notifications.service.NotificationService;
import com.caseflow.workflow.service.WorkflowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HearingServiceTest {

    @Mock private HearingRepository hearingRepository;
    @Mock private ScheduleRepository scheduleRepository;
    @Mock private CaseRepository caseRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;
    @Mock private WorkflowService workflowService;

    @InjectMocks private HearingService hearingService;

    private Hearing testHearing;
    private Schedule testSlot;

    @BeforeEach
    void setUp() {
        testHearing = Hearing.builder().hearingId(1L).caseId(1L).judgeId(3L)
                .hearingDate(LocalDate.now()).hearingTime("10:00 AM")
                .status(Hearing.HearingStatus.SCHEDULED).scheduledBy(2L).build();
        testSlot = Schedule.builder().scheduleId(1L).judgeId(3L)
                .scheduleDate(LocalDate.now()).timeSlot("10:00 AM-11:00 AM")
                .available(true).build();
    }

    @Test
    void getHearingById_success() {
        when(hearingRepository.findById(1L)).thenReturn(Optional.of(testHearing));
        HearingResponse response = hearingService.getHearingById(1L);
        assertEquals(1L, response.getHearingId());
    }

    @Test
    void getHearingById_notFound_throws() {
        when(hearingRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> hearingService.getHearingById(99L));
    }

    @Test
    void getAllHearings_returnsList() {
        when(hearingRepository.findAll()).thenReturn(List.of(testHearing));
        List<HearingResponse> result = hearingService.getAllHearings();
        assertEquals(1, result.size());
    }

    @Test
    void addScheduleSlot_success() {
        User judge = User.builder().userId(3L).role(User.Role.JUDGE).build();
        ScheduleRequest request = new ScheduleRequest();
        request.setJudgeId(3L); request.setScheduleDate(LocalDate.now().plusDays(1));
        request.setTimeSlot("10:00 AM-11:00 AM");

        when(userRepository.findById(3L)).thenReturn(Optional.of(judge));
        when(scheduleRepository.findByJudgeIdAndScheduleDateAndTimeSlot(any(), any(), any()))
                .thenReturn(Optional.empty());
        when(scheduleRepository.save(any(Schedule.class))).thenReturn(testSlot);

        ScheduleResponse response = hearingService.addScheduleSlot(request);
        assertNotNull(response);
    }

    @Test
    void scheduleHearing_caseNotActive_throws() {
        Case testCase = Case.builder().caseId(1L).status(Case.CaseStatus.FILED).build();
        HearingRequest request = new HearingRequest();
        request.setCaseId(1L); request.setJudgeId(3L); request.setScheduleId(1L);
        request.setHearingDate(LocalDate.now()); request.setHearingTime("10:00 AM");
        request.setScheduledBy(2L);

        when(caseRepository.findById(1L)).thenReturn(Optional.of(testCase));

        assertThrows(RuntimeException.class, () -> hearingService.scheduleHearing(request));
    }

    @Test
    void completeHearing_alreadyCompleted_throws() {
        testHearing.setStatus(Hearing.HearingStatus.COMPLETED);
        CompleteHearingRequest request = new CompleteHearingRequest();
        request.setJudgeId(3L); request.setHearingNotes("Test notes for hearing");

        when(hearingRepository.findById(1L)).thenReturn(Optional.of(testHearing));

        assertThrows(RuntimeException.class, () -> hearingService.completeHearing(1L, request));
    }
}
