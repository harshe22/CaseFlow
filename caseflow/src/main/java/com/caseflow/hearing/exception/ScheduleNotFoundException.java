package com.caseflow.hearing.exception;

import com.caseflow.common.exception.ResourceNotFoundException;

public class ScheduleNotFoundException extends ResourceNotFoundException {
    public ScheduleNotFoundException(String message) {
        super(message);
    }
}
