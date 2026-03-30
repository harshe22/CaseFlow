package com.caseflow.appeals.exception;

import com.caseflow.common.exception.InvalidOperationException;

public class InvalidAppealOperationException extends InvalidOperationException {
    public InvalidAppealOperationException(String message) {
        super(message);
    }
}
