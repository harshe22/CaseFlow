package com.caseflow.iam.exception;

import com.caseflow.common.exception.DuplicateResourceException;

public class DuplicateEmailException extends DuplicateResourceException {
    public DuplicateEmailException(String message) {
        super(message);
    }
}
