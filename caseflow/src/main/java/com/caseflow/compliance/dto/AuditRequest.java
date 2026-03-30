package com.caseflow.compliance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AuditRequest {
    @NotNull(message = "Admin ID is required")
    private Long adminId;

    @NotBlank(message = "Scope is required")
    private String scope;

    private String findings;
}
