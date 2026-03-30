package com.caseflow.hearing.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class HearingRequest {

    @NotNull(message = "caseId is required")
    private Long caseId;

    @NotNull(message = "judgeId is required")
    private Long judgeId;

    @NotNull(message = "hearingDate is required")
    @FutureOrPresent(message = "hearingDate must be today or in the future")
    private LocalDate hearingDate;

    @NotBlank(message = "hearingTime is required")
    @Pattern(
            regexp = "^(0?[1-9]|1[0-2]):[0-5]\\d (AM|PM)$",
            message = "hearingTime must be in hh:mm AM/PM format (e.g. 10:00 AM or 2:30 PM)"
    )
    private String hearingTime;

    @NotNull(message = "scheduledBy (clerk/admin userId) is required")
    private Long scheduledBy;

    @NotNull(message = "scheduleId is required")
    private Long scheduleId;
}
