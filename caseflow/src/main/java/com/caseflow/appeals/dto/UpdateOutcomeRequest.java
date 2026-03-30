package com.caseflow.appeals.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateOutcomeRequest {

    @NotBlank(message = "Outcome is required")
    private String outcome;
}
