package com.caseflow.compliance.controller;

import com.caseflow.compliance.dto.*;
import com.caseflow.compliance.entity.Audit;
import com.caseflow.compliance.service.ComplianceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ComplianceController.class)
@AutoConfigureMockMvc(addFilters = false)
class ComplianceControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean
    private ComplianceService complianceService;
    @MockBean private com.caseflow.iam.security.JwtUtil jwtUtil;
    @MockBean private com.caseflow.iam.security.JwtFilter jwtFilter;
    @Test
    void createAudit_success() throws Exception {
        AuditRequest request = new AuditRequest();
        request.setAdminId(1L); request.setScope("Court A");

        AuditResponse response = AuditResponse.builder().auditId(1L).adminId(1L)
                .scope("Court A").date(LocalDate.now()).status(Audit.AuditStatus.OPEN).build();

        when(complianceService.createAudit(any())).thenReturn(response);

        mockMvc.perform(post("/api/audits")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.auditId").value(1));
    }

    @Test
    void createAudit_missingScope_returns400() throws Exception {
        AuditRequest request = new AuditRequest();
        request.setAdminId(1L);

        mockMvc.perform(post("/api/audits")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
