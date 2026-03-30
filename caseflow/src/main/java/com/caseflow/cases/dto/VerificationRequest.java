package com.caseflow.cases.dto;

import com.caseflow.cases.entity.Document;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VerificationRequest {

    @NotNull(message = "Status is required")
    private Document.VerificationStatus status;

    private String rejectionReason;

    @NotNull(message = "Clerk ID is required")
    private Long clerkId;
}
