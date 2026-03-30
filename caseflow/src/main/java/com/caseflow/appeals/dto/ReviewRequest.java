package com.caseflow.appeals.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReviewRequest {

    @NotNull(message = "Judge ID is required")
    private Long judgeId;

    private String notes;
}
