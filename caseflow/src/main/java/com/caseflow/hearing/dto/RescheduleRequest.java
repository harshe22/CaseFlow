package com.caseflow.hearing.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class RescheduleRequest {
    @NotNull(message = "newDate is required")
    @FutureOrPresent(message = "newDate must be today or in the future")
    private LocalDate newDate;

    @NotBlank(message = "newTime is required")
    @Pattern(
            regexp = "^(0?[1-9]|1[0-2]):[0-5]\\d (AM|PM)$",
            message = "newTime must be in hh:mm AM/PM format (e.g. 10:00 AM or 2:30 PM)"
    )
    private String newTime;

    @NotNull(message = "newScheduleId is required")
    private Long newScheduleId;

    @NotBlank(message = "rescheduleReason is required")
    @Size(min = 5, max = 500, message = "rescheduleReason must be between 5 and 500 characters")
    private String rescheduleReason;

    @NotNull(message = "clerkId is required")
    private Long clerkId;
}
