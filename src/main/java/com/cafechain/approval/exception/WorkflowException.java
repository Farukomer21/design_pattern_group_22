package com.cafechain.approval.exception;

/** Base class of every business error in the workflow. */
public class WorkflowException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    public WorkflowException(String message) {
        super(message);
    }
}
