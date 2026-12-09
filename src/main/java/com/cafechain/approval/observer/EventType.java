package com.cafechain.approval.observer;

/** Kinds of events a request publishes to its observers. */
public enum EventType {
    /** A draft was created. */
    CREATED,
    /** The request moved to another state. */
    STATUS_CHANGED,
    /** A rule raised the approval level. */
    LEVEL_RAISED,
    /** The request now waits for a specific approver. */
    ASSIGNED,
    /** One approval step was approved (the request may continue to the next step). */
    STEP_APPROVED,
    /** Informational note (routing, reschedule, follow-up after approval...). */
    NOTE
}
