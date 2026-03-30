package com.caseflow.appeals.exception;

import com.caseflow.common.exception.ResourceNotFoundException;

public class AppealNotFoundException extends ResourceNotFoundException {
    public AppealNotFoundException(String message) {
        super(message);
    }
}
