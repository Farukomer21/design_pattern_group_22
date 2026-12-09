package com.cafechain.approval.gui;

import com.cafechain.approval.domain.Person;
import com.cafechain.approval.observer.EventType;
import com.cafechain.approval.observer.RequestEvent;
import com.cafechain.approval.observer.RequestObserver;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Concrete observer used by the GUI: keeps an inbox of notifications per person, with an unread counter.
 * Approvers are told when a request waits for them; requesters when their request changes.
 */
public final class NotificationCenter implements RequestObserver {

    /** One notification shown in a person's inbox. */
    public record Notification(LocalDate date, long requestId, String text) {
        @Override
        public String toString() {
            return date + "   " + text;
        }
    }

    private static final Set<RequestStatus> REQUESTER_STATUSES =
            EnumSet.of(RequestStatus.IN_REVIEW, RequestStatus.APPROVED, RequestStatus.REJECTED, RequestStatus.EXPIRED);

    private final Map<Person, List<Notification>> inbox = new HashMap<>();
    private final Map<Person, Integer> unread = new HashMap<>();

    @Override
    public void onEvent(RequestEvent e) {
        Request r = e.request();
        String type = r.type().label().toLowerCase();
        if (e.type() == EventType.ASSIGNED && e.assignee() != null) {
            String notes = r.approvalNotesSummary();
            add(e.assignee(), e, "Request #" + r.id() + " (" + type + ", " + r.level() + ") from "
                    + r.requester().name() + " is waiting for your approval."
                    + (notes.isEmpty() ? "" : " Notes so far: " + notes));
        } else if (e.isStatusChange() && REQUESTER_STATUSES.contains(e.to())) {
            add(r.requester(), e, "Your " + type + " request #" + r.id() + " is now " + e.to() + ": " + e.message());
        } else if (e.type() == EventType.LEVEL_RAISED) {
            add(r.requester(), e, "Your request #" + r.id() + " needs more approvals: " + e.message());
        }
    }

    private void add(Person to, RequestEvent e, String text) {
        inbox.computeIfAbsent(to, p -> new ArrayList<>()).add(new Notification(e.date(), e.request().id(), text));
        unread.merge(to, 1, Integer::sum);
    }

    /** Newest first. */
    public List<Notification> of(Person person) {
        List<Notification> list = new ArrayList<>(inbox.getOrDefault(person, List.of()));
        java.util.Collections.reverse(list);
        return list;
    }

    public int unread(Person person) {
        return unread.getOrDefault(person, 0);
    }

    public void markRead(Person person) {
        unread.remove(person);
    }
}
