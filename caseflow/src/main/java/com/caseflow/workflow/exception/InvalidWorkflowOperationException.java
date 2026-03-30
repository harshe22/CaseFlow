package com.caseflow.workflow.exception;

import com.caseflow.common.exception.InvalidOperationException;

public class InvalidWorkflowOperationException extends InvalidOperationException {
    public InvalidWorkflowOperationException(String message) {
        super(message);
    }
}
