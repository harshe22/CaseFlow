package com.caseflow.compliance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ComplianceCheckRequest {
    @NotNull(message = "Admin ID is required")
    private Long adminId;

    private List<Long> caseIds;

    private String dateFrom;
    private String dateTo;
}
