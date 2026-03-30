package com.caseflow.hearing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CompleteHearingRequest {

    @NotNull(message = "judgeId is required")
    private Long judgeId;

    @NotBlank(message = "hearingNotes are required")
    @Size(min = 10, max = 2000, message = "hearingNotes must be between 10 and 2000 characters")
    private String hearingNotes;
}
