package com.caseflow.cases.exception;

import com.caseflow.common.exception.ResourceNotFoundException;

public class CaseNotFoundException extends ResourceNotFoundException {
    public CaseNotFoundException(String message) {
        super(message);
    }
}
