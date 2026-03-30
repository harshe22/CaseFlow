package com.caseflow.appeals.service.impl;

import com.caseflow.appeals.dto.*;
import com.caseflow.appeals.entity.Appeal;
import com.caseflow.appeals.entity.Appeal.AppealStatus;
import com.caseflow.appeals.entity.Review;
import com.caseflow.appeals.entity.Review.ReviewOutcome;
import com.caseflow.appeals.exception.AppealNotFoundException;
import com.caseflow.appeals.exception.InvalidAppealOperationException;
import com.caseflow.appeals.exception.ReviewNotFoundException;
import com.caseflow.appeals.repository.AppealRepository;
import com.caseflow.appeals.repository.ReviewRepository;
import com.caseflow.appeals.service.AppealService;
import com.caseflow.cases.entity.Case;
import com.caseflow.cases.exception.CaseNotFoundException;
import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.common.exception.DuplicateResourceException;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.notifications.dto.NotificationRequest;
import com.caseflow.notifications.enums.NotificationCategory;
import com.caseflow.notifications.service.NotificationService;
import com.caseflow.workflow.service.WorkflowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AppealServiceImpl implements AppealService {

    private final AppealRepository appealRepository;
    private final ReviewRepository reviewRepository;
    private final CaseRepository caseRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final WorkflowService workflowService;

    @Override
    public AppealResponse fileAppeal(AppealRequest request) {
        Case existingCase = caseRepository.findById(request.getCaseId())
                .orElseThrow(() -> new CaseNotFoundException("Case not found: " + request.getCaseId()));

        if (existingCase.getStatus() != Case.CaseStatus.CLOSED) {
            throw new InvalidAppealOperationException("Appeal can only be filed on a CLOSED case. Current: "
                    + existingCase.getStatus());
        }

        if (appealRepository.existsByCaseIdAndStatus(request.getCaseId(), AppealStatus.SUBMITTED)) {
            throw new DuplicateResourceException("A SUBMITTED appeal already exists for case #" + request.getCaseId());
        }

        Appeal appeal = Appeal.builder()
                .caseId(request.getCaseId())
                .filedByUserId(request.getFiledByUserId())
                .filedDate(LocalDate.now())
                .reason(request.getReason())
                .status(AppealStatus.SUBMITTED)
                .build();

        appeal = appealRepository.save(appeal);
        log.info("Appeal filed: appealId={}, caseId={}", appeal.getAppealId(), appeal.getCaseId());

        auditLogService.log(request.getFiledByUserId(), "APPEAL_FILED",
                "AppealID:" + appeal.getAppealId() + ",CaseID:" + appeal.getCaseId());

        notify(request.getFiledByUserId(), appeal.getCaseId(),
                "Your appeal (Appeal #" + appeal.getAppealId() + ") for Case #"
                + appeal.getCaseId() + " has been submitted.",
                NotificationCategory.APPEAL);

        return toAppealResponse(appeal);
    }

    @Override
    public ReviewResponse openForReview(Long appealId, Long judgeId) {
        Appeal appeal = findAppealOrThrow(appealId);

        if (appeal.getStatus() != AppealStatus.SUBMITTED) {
            throw new InvalidAppealOperationException("Appeal #" + appealId
                    + " is not in SUBMITTED state. Current: " + appeal.getStatus());
        }

        if (reviewRepository.existsByCaseIdAndJudgeId(appeal.getCaseId(), judgeId)) {
            throw new DuplicateResourceException("Judge #" + judgeId
                    + " has already reviewed an appeal for case #" + appeal.getCaseId());
        }

        appeal.setStatus(AppealStatus.REVIEWED);
        appealRepository.save(appeal);

        Review review = Review.builder()
                .caseId(appeal.getCaseId())
                .appealId(appealId)
                .judgeId(judgeId)
                .reviewDate(LocalDate.now())
                .build();

        review = reviewRepository.save(review);

        auditLogService.log(judgeId, "APPEAL_REVIEWED",
                "AppealID:" + appealId + ",ReviewID:" + review.getReviewId());

        return toReviewResponse(review);
    }

    @Override
    public ReviewResponse issueDecision(Long appealId, Long judgeId, DecisionRequest request) {
        Appeal appeal = findAppealOrThrow(appealId);

        if (appeal.getStatus() != AppealStatus.REVIEWED) {
            throw new InvalidAppealOperationException("Decision can only be issued on a REVIEWED appeal. Current: "
                    + appeal.getStatus());
        }

        Review review = reviewRepository.findByAppealId(appealId)
                .orElseThrow(() -> new ReviewNotFoundException("No review record for appeal #" + appealId));

        review.setOutcome(request.getOutcome());
        review.setRemarks(request.getRemarks());
        review.setJudgeId(judgeId);
        reviewRepository.save(review);

        appeal.setStatus(AppealStatus.DECIDED);
        appealRepository.save(appeal);

        if (request.getOutcome() == ReviewOutcome.APPEAL_UPHELD
                || request.getOutcome() == ReviewOutcome.RETRIAL_ORDERED) {
            Case existingCase = caseRepository.findById(appeal.getCaseId())
                    .orElseThrow(() -> new CaseNotFoundException("Case not found: " + appeal.getCaseId()));
            existingCase.setStatus(Case.CaseStatus.ACTIVE);
            caseRepository.save(existingCase);
            workflowService.advanceWorkflow(appeal.getCaseId());
            log.info("Appeal {} — case {} re-opened, workflow advanced", request.getOutcome(), appeal.getCaseId());

        } else if (request.getOutcome() == ReviewOutcome.REMANDED) {
            Case existingCase = caseRepository.findById(appeal.getCaseId())
                    .orElseThrow(() -> new CaseNotFoundException("Case not found: " + appeal.getCaseId()));
            existingCase.setStatus(Case.CaseStatus.FILED);
            caseRepository.save(existingCase);
            log.info("Appeal REMANDED — case {} returned to FILED", appeal.getCaseId());

        } else {
            log.info("Appeal {} — case {} remains CLOSED", request.getOutcome(), appeal.getCaseId());
        }

        Case relatedCase = caseRepository.findById(appeal.getCaseId()).orElse(null);
        String msg = "Decision on Appeal #" + appealId + " for Case #" + appeal.getCaseId()
                + ": " + request.getOutcome()
                + (request.getRemarks() != null ? ". " + request.getRemarks() : "");

        notify(appeal.getFiledByUserId(), appeal.getCaseId(), msg, NotificationCategory.APPEAL);
        if (relatedCase != null && relatedCase.getLawyerId() != null) {
            notify(relatedCase.getLawyerId(), appeal.getCaseId(), msg, NotificationCategory.APPEAL);
        }

        auditLogService.log(judgeId, "APPEAL_DECIDED",
                "AppealID:" + appealId + ",Outcome:" + request.getOutcome());

        return toReviewResponse(review);
    }

    @Override @Transactional(readOnly = true)
    public AppealResponse getAppealById(Long appealId) {
        return toAppealResponse(findAppealOrThrow(appealId));
    }

    @Override @Transactional(readOnly = true)
    public List<AppealResponse> getAppealsByCase(Long caseId) {
        return appealRepository.findByCaseId(caseId).stream().map(this::toAppealResponse).toList();
    }

    @Override @Transactional(readOnly = true)
    public List<AppealResponse> getAppealsByUser(Long userId) {
        return appealRepository.findByFiledByUserId(userId).stream().map(this::toAppealResponse).toList();
    }

    @Override @Transactional(readOnly = true)
    public List<AppealResponse> getAppealsByStatus(AppealStatus status) {
        return appealRepository.findByStatus(status).stream().map(this::toAppealResponse).toList();
    }

    @Override @Transactional(readOnly = true)
    public ReviewResponse getReviewByAppeal(Long appealId) {
        Review review = reviewRepository.findByAppealId(appealId)
                .orElseThrow(() -> new ReviewNotFoundException("No review found for appeal #" + appealId));
        return toReviewResponse(review);
    }

    @Override @Transactional(readOnly = true)
    public List<ReviewResponse> getReviewsByCase(Long caseId) {
        return reviewRepository.findByCaseId(caseId).stream().map(this::toReviewResponse).toList();
    }

    @Override @Transactional(readOnly = true)
    public List<ReviewResponse> getReviewsByJudge(Long judgeId) {
        return reviewRepository.findByJudgeId(judgeId).stream().map(this::toReviewResponse).toList();
    }

    @Override
    public ReviewResponse updateReviewOutcome(Long reviewId, String outcome) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ReviewNotFoundException("Review not found: #" + reviewId));

        Review.ReviewOutcome newOutcome;
        try {
            newOutcome = ReviewOutcome.valueOf(outcome.replace(" ", "_").toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidAppealOperationException("Invalid outcome: " + outcome +
                ". Valid values: APPEAL_UPHELD, APPEAL_DISMISSED, PARTIALLY_UPHELD, REMANDED, RETRIAL_ORDERED");
        }

        review.setOutcome(newOutcome);
        reviewRepository.save(review);

        auditLogService.log(review.getJudgeId(), "REVIEW_OUTCOME_UPDATED",
                "ReviewID:" + reviewId + ",Outcome:" + newOutcome);

        return toReviewResponse(review);
    }

    private void notify(Long userId, Long caseId, String message, NotificationCategory category) {
        try {
            NotificationRequest req = new NotificationRequest();
            req.setUserId(userId); req.setCaseId(caseId);
            req.setMessage(message); req.setCategory(category);
            notificationService.createNotification(req);
        } catch (Exception e) {
            log.warn("Notification failed: {}", e.getMessage());
        }
    }

    private Appeal findAppealOrThrow(Long appealId) {
        return appealRepository.findById(appealId)
                .orElseThrow(() -> new AppealNotFoundException("Appeal not found: #" + appealId));
    }

    private AppealResponse toAppealResponse(Appeal a) {
        return AppealResponse.builder()
                .appealId(a.getAppealId()).caseId(a.getCaseId())
                .filedByUserId(a.getFiledByUserId()).filedDate(a.getFiledDate())
                .reason(a.getReason()).status(a.getStatus()).build();
    }

    private ReviewResponse toReviewResponse(Review r) {
        return ReviewResponse.builder()
                .reviewId(r.getReviewId()).caseId(r.getCaseId())
                .appealId(r.getAppealId()).judgeId(r.getJudgeId())
                .reviewDate(r.getReviewDate()).outcome(r.getOutcome())
                .remarks(r.getRemarks()).build();
    }
}
