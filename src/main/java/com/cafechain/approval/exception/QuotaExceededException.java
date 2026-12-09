package com.cafechain.approval.exception;

import java.time.LocalDate;

/** Thrown when a cafe manager has no special request rights left this month. */
public class QuotaExceededException extends WorkflowException {

    private static final long serialVersionUID = 1L;

    private final LocalDate renewsOn;

    public QuotaExceededException(String message, LocalDate renewsOn) {
        super(message);
        this.renewsOn = renewsOn;
    }

    public LocalDate renewsOn() {
        return renewsOn;
    }
}
