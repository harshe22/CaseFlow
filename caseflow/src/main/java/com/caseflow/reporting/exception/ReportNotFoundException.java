package com.caseflow.reporting.exception;

import com.caseflow.common.exception.ResourceNotFoundException;

public class ReportNotFoundException extends ResourceNotFoundException {
    public ReportNotFoundException(String message) {
        super(message);
    }
}
