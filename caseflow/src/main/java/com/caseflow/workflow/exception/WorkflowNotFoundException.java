package com.caseflow.workflow.exception;

import com.caseflow.common.exception.ResourceNotFoundException;

public class WorkflowNotFoundException extends ResourceNotFoundException {
    public WorkflowNotFoundException(String message) {
        super(message);
    }
}
