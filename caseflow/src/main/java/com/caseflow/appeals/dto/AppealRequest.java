package com.caseflow.appeals.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppealRequest {

    @NotNull(message = "Case ID is required")
    private Long caseId;

    @NotNull(message = "Filed By User ID is required")
    private Long filedByUserId;

    @NotBlank(message = "Reason cannot be blank")
    private String reason;
}
