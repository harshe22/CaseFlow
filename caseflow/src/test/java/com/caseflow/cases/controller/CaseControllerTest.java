package com.caseflow.cases.controller;

import com.caseflow.cases.dto.*;
import com.caseflow.cases.entity.Case;
import com.caseflow.cases.service.CaseService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CaseController.class)
@AutoConfigureMockMvc(addFilters = false)
class CaseControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean
    private CaseService caseService;
    @MockBean private com.caseflow.iam.security.JwtUtil jwtUtil;
    @MockBean private com.caseflow.iam.security.JwtFilter jwtFilter;
    @Test
    void fileCase_success() throws Exception {
        CaseRequest request = new CaseRequest();
        request.setTitle("Test Case"); request.setLitigantId(1L);

        CaseResponse response = new CaseResponse();
        response.setCaseId(1L); response.setTitle("Test Case");
        response.setStatus(Case.CaseStatus.FILED);

        when(caseService.fileCase(any(CaseRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/cases/file")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Test Case"));
    }

    @Test
    void fileCase_missingTitle_returns400() throws Exception {
        CaseRequest request = new CaseRequest();
        request.setLitigantId(1L);

        mockMvc.perform(post("/api/cases/file")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAllCases_success() throws Exception {
        CaseResponse response = new CaseResponse();
        response.setCaseId(1L); response.setTitle("Test");

        when(caseService.getAllCases()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/cases"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].caseId").value(1));
    }

    @Test
    void getCaseById_success() throws Exception {
        CaseResponse response = new CaseResponse();
        response.setCaseId(1L); response.setTitle("Test");

        when(caseService.getCaseById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/cases/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caseId").value(1));
    }
}
