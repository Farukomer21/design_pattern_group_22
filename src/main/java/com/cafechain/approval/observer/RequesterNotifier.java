package com.cafechain.approval.observer;

import com.cafechain.approval.domain.Person;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Concrete observer that notifies the person who opened the request when something important
 * happens to it: it enters review, gets approved, rejected or expires, or its level is raised.
 * The "notification" is simulated as a console message.
 */
public final class RequesterNotifier implements RequestObserver {

    private static final Set<RequestStatus> NOTIFY_ON =
            EnumSet.of(RequestStatus.IN_REVIEW, RequestStatus.APPROVED, RequestStatus.REJECTED, RequestStatus.EXPIRED);

    private final Consumer<String> output;

    public RequesterNotifier(Consumer<String> output) {
        this.output = Objects.requireNonNull(output);
    }

    @Override
    public void onEvent(RequestEvent e) {
        Request r = e.request();
        Person requester = r.requester();
        if (e.isStatusChange() && NOTIFY_ON.contains(e.to())) {
            send(requester, "your " + r.type().label().toLowerCase() + " request #" + r.id()
                    + " is now " + e.to() + " - " + e.message());
        } else if (e.type() == EventType.LEVEL_RAISED) {
            send(requester, "request #" + r.id() + " needs more approvals: " + e.message());
        }
    }

    private void send(Person to, String text) {
        output.accept("NOTIFY  -> " + to.name() + ": " + text);
    }
}
