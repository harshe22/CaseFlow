package com.caseflow.hearing.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import java.time.LocalDate;

@Data
public class ScheduleRequest {

    @NotNull(message = "judgeId is required")
    private Long judgeId;

    @NotNull(message = "scheduleDate is required")
    @FutureOrPresent(message = "scheduleDate must be today or in the future")
    private LocalDate scheduleDate;
    @NotBlank(message = "timeSlot is required")
    @Pattern(
            regexp = "^(0?[1-9]|1[0-2]):[0-5]\\d (AM|PM)-(0?[1-9]|1[0-2]):[0-5]\\d (AM|PM)$",
            message = "timeSlot must be in hh:mm AM-hh:mm PM format (e.g. 10:00 AM-11:00 AM)"
    )
    private String timeSlot;
}
