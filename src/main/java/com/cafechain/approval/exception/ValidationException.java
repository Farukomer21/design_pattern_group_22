package com.cafechain.approval.exception;

/** Thrown when a request is malformed (missing or invalid fields). The request stays a draft. */
public class ValidationException extends WorkflowException {

    private static final long serialVersionUID = 1L;
    public ValidationException(String message) {
        super(message);
    }
}
