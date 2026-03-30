package com.caseflow.notifications.repository;

import com.caseflow.notifications.entity.Notification;
import com.caseflow.notifications.enums.NotificationCategory;
import com.caseflow.notifications.enums.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserId(Long userId);
    List<Notification> findByUserIdAndStatus(Long userId, NotificationStatus status);
    List<Notification> findByCaseId(Long caseId);
    List<Notification> findByCategory(NotificationCategory category);
    long countByUserIdAndStatus(Long userId, NotificationStatus status);
}
