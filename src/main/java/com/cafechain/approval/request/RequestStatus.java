package com.cafechain.approval.request;

/** Externally visible status of a request. Each value corresponds to one {@link RequestState} class. */
public enum RequestStatus {
    DRAFT,
    SUBMITTED,
    IN_REVIEW,
    APPROVED,
    REJECTED,
    CANCELLED,
    EXPIRED;

    /** Statuses that count as "really sent" for monthly limits and quotas. */
    public boolean countsAsActive() {
        return this == SUBMITTED || this == IN_REVIEW || this == APPROVED || this == EXPIRED;
    }
}
