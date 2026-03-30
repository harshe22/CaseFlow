package com.caseflow.notifications.service;

import com.caseflow.iam.repository.UserRepository;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.notifications.dto.NotificationRequest;
import com.caseflow.notifications.dto.NotificationResponse;
import com.caseflow.notifications.entity.Notification;
import com.caseflow.notifications.exception.NotificationNotFoundException;
import com.caseflow.notifications.repository.NotificationRepository;
import com.caseflow.notifications.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.caseflow.notifications.enums.NotificationStatus;
import com.caseflow.notifications.enums.NotificationCategory;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private UserRepository userRepository;

    @InjectMocks private NotificationServiceImpl notificationService;

    @Test
    void createNotification_success() {
        NotificationRequest request = new NotificationRequest();
        request.setUserId(1L);
        request.setMessage("Test");
        request.setCategory(NotificationCategory.CASE);

        Notification notification = Notification.builder()
                .notificationId(1L).userId(1L).message("Test")
                .category(NotificationCategory.CASE).status(NotificationStatus.UNREAD)
                .createdDate(LocalDateTime.now()).build();

        // Mock user existence
        when(userRepository.existsById(1L)).thenReturn(true);

        // Mock save
        when(notificationRepository.save(any())).thenReturn(notification);

        NotificationResponse response = notificationService.createNotification(request);
        assertNotNull(response);
        assertEquals(1L, response.getNotificationId());

    }

    @Test
    void getById_notFound_throws() {
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotificationNotFoundException.class, () -> notificationService.getById(99L));
    }


    @Test
    void getByUser_returnsList() {
        Notification n = Notification.builder()
                .notificationId(1L).userId(1L)
                .message("Test").category(NotificationCategory.CASE)
                .status(NotificationStatus.UNREAD)
                .createdDate(LocalDateTime.now()).build();


        when(userRepository.existsById(1L)).thenReturn(true);


        when(notificationRepository.findByUserId(1L)).thenReturn(List.of(n));

        List<NotificationResponse> result = notificationService.getByUser(1L);
        assertEquals(1, result.size());
    }




    @Test
    void countUnreadForUser_returnsCount() {
        // Mock user existence
        when(userRepository.existsById(1L)).thenReturn(true);

        // Mock repository count
        when(notificationRepository.countByUserIdAndStatus(1L, NotificationStatus.UNREAD))
                .thenReturn(5L);

        long count = notificationService.countUnreadForUser(1L);
        assertEquals(5L, count);
    }


}
