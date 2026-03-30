package com.caseflow.appeals.service;

import com.caseflow.appeals.dto.*;
import com.caseflow.appeals.entity.Appeal;
import com.caseflow.appeals.entity.Review;
import com.caseflow.appeals.exception.AppealNotFoundException;
import com.caseflow.appeals.exception.InvalidAppealOperationException;
import com.caseflow.appeals.repository.AppealRepository;
import com.caseflow.appeals.repository.ReviewRepository;
import com.caseflow.appeals.service.impl.AppealServiceImpl;
import com.caseflow.cases.entity.Case;
import com.caseflow.cases.repository.CaseRepository;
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
class AppealServiceTest {

    @Mock private AppealRepository appealRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private CaseRepository caseRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;
    @Mock private WorkflowService workflowService;

    @InjectMocks private AppealServiceImpl appealService;

    private Appeal testAppeal;
    private Case testCase;

    @BeforeEach
    void setUp() {
        testCase = Case.builder().caseId(1L).status(Case.CaseStatus.CLOSED)
                .litigantId(1L).lawyerId(2L).build();
        testAppeal = Appeal.builder().appealId(1L).caseId(1L).filedByUserId(1L)
                .filedDate(LocalDate.now()).reason("Test").status(Appeal.AppealStatus.SUBMITTED).build();
    }

    @Test
    void fileAppeal_success() {
        AppealRequest request = new AppealRequest();
        request.setCaseId(1L); request.setFiledByUserId(1L); request.setReason("Test reason");

        when(caseRepository.findById(1L)).thenReturn(Optional.of(testCase));
        when(appealRepository.existsByCaseIdAndStatus(1L, Appeal.AppealStatus.SUBMITTED)).thenReturn(false);
        when(appealRepository.save(any(Appeal.class))).thenReturn(testAppeal);

        AppealResponse response = appealService.fileAppeal(request);
        assertNotNull(response);
        assertEquals(1L, response.getAppealId());
    }

    @Test
    void fileAppeal_caseNotClosed_throws() {
        testCase.setStatus(Case.CaseStatus.ACTIVE);
        AppealRequest request = new AppealRequest();
        request.setCaseId(1L); request.setFiledByUserId(1L); request.setReason("Test");

        when(caseRepository.findById(1L)).thenReturn(Optional.of(testCase));

        assertThrows(InvalidAppealOperationException.class, () -> appealService.fileAppeal(request));
    }

    @Test
    void getAppealById_notFound_throws() {
        when(appealRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(AppealNotFoundException.class, () -> appealService.getAppealById(99L));
    }

    @Test
    void getAppealById_success() {
        when(appealRepository.findById(1L)).thenReturn(Optional.of(testAppeal));
        AppealResponse response = appealService.getAppealById(1L);
        assertEquals(1L, response.getAppealId());
    }

    @Test
    void getAppealsByCase_returnsList() {
        when(appealRepository.findByCaseId(1L)).thenReturn(List.of(testAppeal));
        List<AppealResponse> result = appealService.getAppealsByCase(1L);
        assertEquals(1, result.size());
    }

    @Test
    void openForReview_notSubmitted_throws() {
        testAppeal.setStatus(Appeal.AppealStatus.DECIDED);
        when(appealRepository.findById(1L)).thenReturn(Optional.of(testAppeal));
        assertThrows(InvalidAppealOperationException.class, () -> appealService.openForReview(1L, 3L));
    }

    @Test
    void openForReview_success() {
        Review review = Review.builder().reviewId(1L).caseId(1L).appealId(1L)
                .judgeId(3L).reviewDate(LocalDate.now()).build();

        when(appealRepository.findById(1L)).thenReturn(Optional.of(testAppeal));
        when(reviewRepository.existsByCaseIdAndJudgeId(1L, 3L)).thenReturn(false);
        when(appealRepository.save(any(Appeal.class))).thenReturn(testAppeal);
        when(reviewRepository.save(any(Review.class))).thenReturn(review);

        ReviewResponse response = appealService.openForReview(1L, 3L);
        assertNotNull(response);
    }
}
