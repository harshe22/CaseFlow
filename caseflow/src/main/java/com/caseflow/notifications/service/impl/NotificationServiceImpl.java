package com.caseflow.notifications.service.impl;

import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.iam.repository.UserRepository;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.notifications.dto.NotificationRequest;
import com.caseflow.notifications.dto.NotificationResponse;
import com.caseflow.notifications.entity.Notification;
import com.caseflow.notifications.enums.NotificationStatus;
import com.caseflow.notifications.exception.NotificationNotFoundException;
import com.caseflow.notifications.repository.NotificationRepository;
import com.caseflow.notifications.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final AuditLogService auditLogService;
    private final UserRepository userRepository;
    private final CaseRepository caseRepository;

    @Override
    public NotificationResponse createNotification(NotificationRequest request) {
        validateUser(request.getUserId());

        if (request.getCaseId() != null) {
            validateCase(request.getCaseId());
        }

        if(request.getMessage() == null || request.getMessage().isBlank()) {
            throw new IllegalArgumentException("Notification message cannot be empty");
        }

        Notification notification = Notification.builder()
                .userId(request.getUserId())
                .caseId(request.getCaseId())
                .message(request.getMessage())
                .category(request.getCategory())
                .status(NotificationStatus.UNREAD)
                .createdDate(LocalDateTime.now())
                .build();

        notification = notificationRepository.save(notification);
        log.info("Notification created: id={}, userId={}, category={}",
                notification.getNotificationId(), notification.getUserId(), notification.getCategory());

        deliverEmail(notification.getUserId(), notification.getMessage());

        auditLogService.log(notification.getUserId(), "NOTIFICATION_SENT",
                "NotifID:" + notification.getNotificationId() + ",Category:" + notification.getCategory());

        return toResponse(notification);
    }

    @Override
    public NotificationResponse markAsRead(Long notificationId) {
        Notification notification = findOrThrow(notificationId);
        notification.setStatus(NotificationStatus.READ);
        notificationRepository.save(notification);
        return toResponse(notification);
    }

    @Override
    public void markAllAsReadForUser(Long userId) {
        validateUser(userId);

        List<Notification> unread = notificationRepository.findByUserIdAndStatus(userId, NotificationStatus.UNREAD);
        unread.forEach(n -> n.setStatus(NotificationStatus.READ));
        notificationRepository.saveAll(unread);
        log.info("Marked {} notifications as READ for userId={}", unread.size(), userId);
    }

    @Override @Transactional(readOnly = true)
    public NotificationResponse getById(Long notificationId) { return toResponse(findOrThrow(notificationId)); }

    @Override @Transactional(readOnly = true)
    public List<NotificationResponse> getByUser(Long userId) {
        validateUser(userId);
        return notificationRepository.findByUserId(userId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override @Transactional(readOnly = true)
    public List<NotificationResponse> getByUserAndStatus(Long userId, NotificationStatus status) {
        validateUser(userId);
        return notificationRepository.findByUserIdAndStatus(userId, status)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override @Transactional(readOnly = true)
    public List<NotificationResponse> getByCase(Long caseId) {
        validateUser(caseId);
        return notificationRepository.findByCaseId(caseId).stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override @Transactional(readOnly = true)
    public long countUnreadForUser(Long userId) {
        validateUser(userId);
        return notificationRepository.countByUserIdAndStatus(userId, NotificationStatus.UNREAD);
    }

    private void deliverEmail(Long userId, String message) {

        userRepository.findById(userId).ifPresentOrElse(
            user -> log.info("[EMAIL MOCK] To: {} | Message: {}", user.getEmail(), message),
            () -> log.warn("Email delivery failed for userId={}: User not found", userId)
        );

//        try {
//            userRepository.findById(userId).ifPresent(user ->
//                log.info("[EMAIL MOCK] To: {} | Message: {}", user.getEmail(), message)
//            );
//        } catch (Exception e) {
//            log.warn("Email delivery failed for userId={}: {}", userId, e.getMessage());
//        }
    }

    private Notification findOrThrow(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found: #" + id));
    }

    private NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
                .notificationId(n.getNotificationId()).userId(n.getUserId())
                .caseId(n.getCaseId()).message(n.getMessage())
                .category(n.getCategory()).status(n.getStatus())
                .createdDate(n.getCreatedDate()).build();
    }


    private void validateUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new com.caseflow.common.exception.ResourceNotFoundException(
                    "User not found with id: " + userId);
        }
    }

    private void validateCase(Long caseId) {
        if (!caseRepository.existsById(caseId)) {
            throw new com.caseflow.common.exception.ResourceNotFoundException(
                    "Case not found with id: " + caseId);
        }
    }

//    @Override
//    public void deleteNotification(Long notificationId) {
//        Notification notification=findOrThrow(notificationId);
//        notificationRepository.delete(notification);
//        log.info("Notification deleted: id={}",notificationId);
//
//        auditLogService.log(notification.getUserId(),"NOTIFICATION_DELETED",
//                "NotifID:" + notificationId);
//    }


}
