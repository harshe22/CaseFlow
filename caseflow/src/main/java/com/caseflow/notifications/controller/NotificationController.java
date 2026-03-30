package com.caseflow.notifications.controller;

import com.caseflow.notifications.dto.NotificationRequest;
import com.caseflow.notifications.dto.NotificationResponse;
import com.caseflow.notifications.enums.NotificationStatus;
import com.caseflow.notifications.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "8. Notifications ",
     description = "Module 8 — Notification hub")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','CLERK')")
    @Operation(summary = "Create and send a notification manually" ,
    description = "Category=CASE,HEARING,APPEAL,COMPLIANCE")
    public ResponseEntity<NotificationResponse> createNotification(
            @Valid @RequestBody NotificationRequest request) {
        NotificationResponse response = notificationService.createNotification(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Get a specific notification by notificationId")
    public ResponseEntity<NotificationResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.getById(id));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Get all notifications for a user with userId")
    public ResponseEntity<List<NotificationResponse>> getByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(notificationService.getByUser(userId));
    }

    @GetMapping("/user/{userId}/unread")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Get all unread notifications for a user with userId")
    public ResponseEntity<List<NotificationResponse>> getUnread(@PathVariable Long userId) {
        return ResponseEntity.ok(
                notificationService.getByUserAndStatus(userId, NotificationStatus.UNREAD));
    }

    @GetMapping("/user/{userId}/count")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Get unread notification count for a user with userId")
    public ResponseEntity<Map<String, Long>> getUnreadCount(@PathVariable Long userId) {
        return ResponseEntity.ok(
                Map.of("unreadCount", notificationService.countUnreadForUser(userId)));
    }

    @GetMapping("/case/{caseId}")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Get all notifications for a particular case with caseId")
    public ResponseEntity<List<NotificationResponse>> getByCase(@PathVariable Long caseId) {
        return ResponseEntity.ok(notificationService.getByCase(caseId));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Mark a single notification as read with NotificationId")
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    @PatchMapping("/user/{userId}/read-all")
    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
    @Operation(summary = "Mark all notifications as read for a with userId")
    public ResponseEntity<Map<String, String>> markAllRead(@PathVariable Long userId) {
        notificationService.markAllAsReadForUser(userId);
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read for userId: " + userId));
    }

//    @DeleteMapping("/{id}")
//    @PreAuthorize("hasAnyRole('ADMIN','CLERK','JUDGE','LAWYER','LITIGANT')")
//    @Operation(summary = "Delete a notification by Notification ID")
//    public ResponseEntity<Map<String,String>> deleteNotification(@PathVariable Long id){
//        notificationService.deleteNotification(id);
//        return ResponseEntity.ok(Map.of("message","Notification deleted successfully: id=" + id));
//    }
}
