package com.caseflow.appeals.controller;

import com.caseflow.appeals.dto.*;
import com.caseflow.appeals.entity.Appeal;
import com.caseflow.appeals.service.AppealService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AppealController.class)
@AutoConfigureMockMvc(addFilters = false)
class AppealControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean
    private AppealService appealService;
    @MockBean private com.caseflow.iam.security.JwtUtil jwtUtil;
    @MockBean private com.caseflow.iam.security.JwtFilter jwtFilter;
    @Test
    void fileAppeal_success() throws Exception {
        AppealRequest request = new AppealRequest();
        request.setCaseId(1L); request.setFiledByUserId(1L); request.setReason("Test");

        AppealResponse response = AppealResponse.builder().appealId(1L).caseId(1L)
                .status(Appeal.AppealStatus.SUBMITTED).filedDate(LocalDate.now()).build();

        when(appealService.fileAppeal(any())).thenReturn(response);

        mockMvc.perform(post("/api/appeals")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.appealId").value(1));
    }

    @Test
    void getAppealsByCase_success() throws Exception {
        AppealResponse response = AppealResponse.builder().appealId(1L).caseId(1L).build();
        when(appealService.getAppealsByCase(1L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/appeals/case/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].appealId").value(1));
    }

    @Test
    void fileAppeal_missingReason_returns400() throws Exception {
        AppealRequest request = new AppealRequest();
        request.setCaseId(1L); request.setFiledByUserId(1L);

        mockMvc.perform(post("/api/appeals")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
