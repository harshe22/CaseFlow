package com.caseflow.appeals.service;

import com.caseflow.appeals.dto.*;
import com.caseflow.appeals.entity.Appeal.AppealStatus;
import java.util.List;

public interface AppealService {
    AppealResponse fileAppeal(AppealRequest request);
    AppealResponse getAppealById(Long appealId);
    List<AppealResponse> getAppealsByCase(Long caseId);
    List<AppealResponse> getAppealsByUser(Long userId);
    List<AppealResponse> getAppealsByStatus(AppealStatus status);

    ReviewResponse openForReview(Long appealId, Long judgeId);
    ReviewResponse issueDecision(Long appealId, Long judgeId, DecisionRequest request);
    ReviewResponse getReviewByAppeal(Long appealId);

    List<ReviewResponse> getReviewsByCase(Long caseId);
    List<ReviewResponse> getReviewsByJudge(Long judgeId);
    ReviewResponse updateReviewOutcome(Long reviewId, String outcome);
}
