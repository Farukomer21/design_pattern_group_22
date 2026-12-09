package com.cafechain.approval.observer;

import com.cafechain.approval.domain.Person;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;

import java.time.LocalDate;

/**
 * What observers receive.
 *
 * @param request  the subject that changed
 * @param type     kind of change
 * @param from     status before (equals {@code to} for events that do not change the status; null on creation)
 * @param to       status after
 * @param actor    who caused it (null = the system, e.g. a rule or the end-of-day job)
 * @param assignee for ASSIGNED events: the approver the request now waits for
 * @param message  human readable detail
 * @param date     business date of the event
 */
public record RequestEvent(Request request, EventType type, RequestStatus from, RequestStatus to,
                           Person actor, Person assignee, String message, LocalDate date) {

    public boolean isStatusChange() {
        return type == EventType.STATUS_CHANGED;
    }
}
