package com.caseflow.reporting.controller;

import com.caseflow.reporting.dto.ReportRequest;
import com.caseflow.reporting.dto.ReportResponse;
import com.caseflow.reporting.entity.Report;
import com.caseflow.reporting.service.ReportService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReportController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReportControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean
    private ReportService reportService;
    @MockBean private com.caseflow.iam.security.JwtUtil jwtUtil;
    @MockBean private com.caseflow.iam.security.JwtFilter jwtFilter;
    @Test
    void generateReport_success() throws Exception {
        ReportRequest request = new ReportRequest();
        request.setRequestedBy(1L); request.setScope(Report.ReportScope.COURT);
        request.setScopeValue("Main Court");

        ReportResponse response = ReportResponse.builder().reportId(1L)
                .scope(Report.ReportScope.COURT).scopeValue("Main Court")
                .generatedDate(LocalDate.now()).requestedBy(1L).build();

        when(reportService.generateReport(any())).thenReturn(response);

        mockMvc.perform(post("/api/reports")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportId").value(1));
    }

    @Test
    void getReportById_success() throws Exception {
        ReportResponse response = ReportResponse.builder().reportId(1L)
                .scope(Report.ReportScope.COURT).build();
        when(reportService.getReportById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/reports/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportId").value(1));
    }
}
