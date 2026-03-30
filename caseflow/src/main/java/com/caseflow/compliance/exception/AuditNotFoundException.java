package com.caseflow.compliance.exception;

import com.caseflow.common.exception.ResourceNotFoundException;

public class AuditNotFoundException extends ResourceNotFoundException {
    public AuditNotFoundException(String message) {
        super(message);
    }
}
