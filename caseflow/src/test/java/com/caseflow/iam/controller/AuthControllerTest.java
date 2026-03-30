package com.caseflow.iam.controller;

import com.caseflow.iam.dto.*;
import com.caseflow.iam.entity.User;
import com.caseflow.iam.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean
    private UserService userService;
    @MockBean private com.caseflow.iam.security.JwtUtil jwtUtil;
    @MockBean private com.caseflow.iam.security.JwtFilter jwtFilter;
    @Test
    void register_success() throws Exception {
        UserRequest request = new UserRequest();
        request.setName("Test User"); request.setEmail("test@gmail.com");
        request.setPhone("1234567890"); request.setPassword("pass123");
        request.setRole(User.Role.LITIGANT);

        UserResponse response = new UserResponse();
        response.setUserId(1L); response.setName("Test User");
        response.setEmail("test@gmail.com"); response.setRole(User.Role.LITIGANT);

        when(userService.registerLitigant(any(UserRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test User"));
    }

    @Test
    void login_success() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("test@gmail.com"); request.setPassword("pass123");

        LoginResponse response = new LoginResponse("jwt-token", "LITIGANT", "Test");
        when(userService.login(any(LoginRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"));
    }

    @Test
    void register_missingName_returns400() throws Exception {
        UserRequest request = new UserRequest();
        request.setEmail("test@gmail.com"); request.setPhone("1234567890");
        request.setPassword("pass123"); request.setRole(User.Role.LITIGANT);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
