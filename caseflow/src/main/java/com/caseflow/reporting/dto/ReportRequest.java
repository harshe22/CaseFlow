package com.caseflow.reporting.dto;

import com.caseflow.reporting.entity.Report.ReportScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReportRequest {

    @NotNull(message = "Requested By (admin userId) is required")
    private Long requestedBy;

    @NotNull(message = "Scope is required")
    private ReportScope scope;

    @NotBlank(message = "Scope value is required")
    private String scopeValue;
}
