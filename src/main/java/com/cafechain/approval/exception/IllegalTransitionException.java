package com.cafechain.approval.exception;

/** Thrown when an operation is not allowed in the request's current state (State pattern guard). */
public class IllegalTransitionException extends WorkflowException {

    private static final long serialVersionUID = 1L;
    public IllegalTransitionException(String message) {
        super(message);
    }
}
