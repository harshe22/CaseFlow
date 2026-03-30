package com.caseflow.cases.exception;

import com.caseflow.common.exception.InvalidOperationException;

public class InvalidCaseOperationException extends InvalidOperationException {
    public InvalidCaseOperationException(String message) {
        super(message);
    }
}
