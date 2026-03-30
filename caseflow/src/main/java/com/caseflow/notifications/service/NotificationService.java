package com.caseflow.notifications.service;

import com.caseflow.notifications.dto.NotificationRequest;
import com.caseflow.notifications.dto.NotificationResponse;
import com.caseflow.notifications.enums.NotificationStatus;

import java.util.List;

public interface NotificationService {
    NotificationResponse createNotification(NotificationRequest request);
    NotificationResponse markAsRead(Long notificationId);
    void markAllAsReadForUser(Long userId);
    NotificationResponse getById(Long notificationId);
    List<NotificationResponse> getByUser(Long userId);
    List<NotificationResponse> getByUserAndStatus(Long userId, NotificationStatus status);
    List<NotificationResponse> getByCase(Long caseId);
    long countUnreadForUser(Long userId);
//    void deleteNotification(Long notificationId);
}
