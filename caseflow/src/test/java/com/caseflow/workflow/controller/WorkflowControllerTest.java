package com.caseflow.workflow.controller;

import com.caseflow.workflow.dto.WorkflowStageResponse;
import com.caseflow.workflow.entity.WorkflowStage;
import com.caseflow.workflow.service.WorkflowService;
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

@WebMvcTest(WorkflowController.class)
@AutoConfigureMockMvc(addFilters = false)
class WorkflowControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean
    private WorkflowService workflowService;
    @MockBean private com.caseflow.iam.security.JwtUtil jwtUtil;
    @MockBean private com.caseflow.iam.security.JwtFilter jwtFilter;
    @Test
    void getStagesByCase_success() throws Exception {
        WorkflowStageResponse response = new WorkflowStageResponse();
        response.setStageId(1L); response.setCaseId(1L);
        response.setStageName("Intake"); response.setActive(true);

        when(workflowService.getStagesByCaseId(1L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/workflow/cases/1/stages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stageName").value("Intake"));
    }
}
