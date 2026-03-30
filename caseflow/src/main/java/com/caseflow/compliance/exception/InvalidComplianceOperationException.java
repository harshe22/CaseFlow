package com.caseflow.compliance.exception;

import com.caseflow.common.exception.InvalidOperationException;

public class InvalidComplianceOperationException extends InvalidOperationException {
    public InvalidComplianceOperationException(String message) {
        super(message);
    }
}
