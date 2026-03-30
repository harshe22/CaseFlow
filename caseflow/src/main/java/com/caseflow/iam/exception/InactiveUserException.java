package com.caseflow.iam.exception;

import com.caseflow.common.exception.InvalidOperationException;

public class InactiveUserException extends InvalidOperationException {
    public InactiveUserException(String message) {
        super(message);
    }
}
