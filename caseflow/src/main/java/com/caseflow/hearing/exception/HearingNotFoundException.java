package com.caseflow.hearing.exception;

import com.caseflow.common.exception.ResourceNotFoundException;

public class HearingNotFoundException extends ResourceNotFoundException {
    public HearingNotFoundException(String message) {
        super(message);
    }
}
