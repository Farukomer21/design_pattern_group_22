package com.cafechain.approval.exception;

/** Thrown when someone acts on a request they are not responsible for. */
public class NotAuthorizedException extends WorkflowException {

    private static final long serialVersionUID = 1L;
    public NotAuthorizedException(String message) {
        super(message);
    }
}
