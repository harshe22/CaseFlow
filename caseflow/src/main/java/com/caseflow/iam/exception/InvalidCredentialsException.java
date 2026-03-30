package com.caseflow.iam.exception;

import com.caseflow.common.exception.BadRequestException;

public class InvalidCredentialsException extends BadRequestException {
    public InvalidCredentialsException(String message) {
        super(message);
    }
}
