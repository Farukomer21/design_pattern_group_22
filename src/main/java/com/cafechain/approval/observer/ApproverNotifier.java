package com.cafechain.approval.observer;

import com.cafechain.approval.request.Request;

import java.util.Objects;
import java.util.function.Consumer;

/** Concrete observer that tells an approver that a request is waiting for their decision. */
public final class ApproverNotifier implements RequestObserver {

    private final Consumer<String> output;

    public ApproverNotifier(Consumer<String> output) {
        this.output = Objects.requireNonNull(output);
    }

    @Override
    public void onEvent(RequestEvent e) {
        if (e.type() != EventType.ASSIGNED || e.assignee() == null) {
            return;
        }
        Request r = e.request();
        String notes = r.approvalNotesSummary();
        output.accept("NOTIFY  -> " + e.assignee().name() + ": " + r.type().label().toLowerCase()
                + " request #" + r.id() + " (" + r.level() + ") from " + r.requester().name()
                + " is waiting for your approval" + (notes.isEmpty() ? "" : ". Notes so far: " + notes));
    }
}
