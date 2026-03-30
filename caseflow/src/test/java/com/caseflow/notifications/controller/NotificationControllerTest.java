package com.caseflow.notifications.controller;

import com.caseflow.notifications.dto.NotificationResponse;
import com.caseflow.notifications.entity.Notification;
import com.caseflow.notifications.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.caseflow.notifications.enums.NotificationStatus;
import com.caseflow.notifications.enums.NotificationCategory;




@WebMvcTest(NotificationController.class)
@AutoConfigureMockMvc(addFilters = false)
class NotificationControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean
    private NotificationService notificationService;
    @MockBean private com.caseflow.iam.security.JwtUtil jwtUtil;
    @MockBean private com.caseflow.iam.security.JwtFilter jwtFilter;
    @Test
    void getByUser_success() throws Exception {
        NotificationResponse response = NotificationResponse.builder()
                .notificationId(1L).userId(1L).message("Test")
                .category(NotificationCategory.CASE)
                .status(NotificationStatus.UNREAD)
                .createdDate(LocalDateTime.now()).build();

        when(notificationService.getByUser(1L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/notifications/user/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].notificationId").value(1));
    }


    @Test
    void getUnreadCount_success() throws Exception {
        when(notificationService.countUnreadForUser(1L)).thenReturn(3L);

        mockMvc.perform(get("/api/notifications/user/1/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(3));
    }

}
