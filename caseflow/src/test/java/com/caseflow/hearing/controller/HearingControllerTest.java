package com.caseflow.hearing.controller;

import com.caseflow.hearing.dto.*;
import com.caseflow.hearing.entity.Hearing;
import com.caseflow.hearing.service.HearingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(HearingController.class)
@AutoConfigureMockMvc(addFilters = false)
class HearingControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean
    private HearingService hearingService;
    @MockBean private com.caseflow.iam.security.JwtUtil jwtUtil;
    @MockBean private com.caseflow.iam.security.JwtFilter jwtFilter;
    @Test
    void getAllHearings_success() throws Exception {
        HearingResponse response = new HearingResponse();
        response.setHearingId(1L); response.setCaseId(1L);
        response.setStatus(Hearing.HearingStatus.SCHEDULED);

        when(hearingService.getAllHearings()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/hearings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].hearingId").value(1));
    }

    @Test
    void getHearingById_success() throws Exception {
        HearingResponse response = new HearingResponse();
        response.setHearingId(1L); response.setCaseId(1L);

        when(hearingService.getHearingById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/hearings/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hearingId").value(1));
    }
}
