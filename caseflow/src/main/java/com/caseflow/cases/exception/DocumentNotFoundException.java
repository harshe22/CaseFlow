package com.caseflow.cases.exception;

import com.caseflow.common.exception.ResourceNotFoundException;

public class DocumentNotFoundException extends ResourceNotFoundException {
    public DocumentNotFoundException(String message) {
        super(message);
    }
}
