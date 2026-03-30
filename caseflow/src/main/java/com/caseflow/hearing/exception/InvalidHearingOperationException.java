package com.caseflow.hearing.exception;

import com.caseflow.common.exception.InvalidOperationException;

public class InvalidHearingOperationException extends InvalidOperationException {
    public InvalidHearingOperationException(String message) {
        super(message);
    }
}
