package com.cafechain.approval;

import com.cafechain.approval.observer.ApproverNotifier;
import com.cafechain.approval.observer.EventType;
import com.cafechain.approval.observer.RequestEvent;
import com.cafechain.approval.observer.RequesterNotifier;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.cafechain.approval.TestFixture.tl;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ObserverTest {

    private final TestFixture f = new TestFixture();

    @Test
    void observersReceiveEveryChangeInOrder() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 40, "kg", tl("10000"));
        f.service.submit(r.id(), f.elif);
        f.service.approve(r.id(), f.selin, null);
        f.service.approve(r.id(), f.ece, null);

        List<EventType> types = f.events.stream().map(RequestEvent::type).toList();
        assertEquals(List.of(
                EventType.CREATED,
                EventType.STATUS_CHANGED,   // DRAFT -> SUBMITTED
                EventType.STATUS_CHANGED,   // SUBMITTED -> IN_REVIEW
                EventType.ASSIGNED,         // regional manager
                EventType.STEP_APPROVED,
                EventType.ASSIGNED,         // HQ food manager
                EventType.STEP_APPROVED,
                EventType.STATUS_CHANGED    // IN_REVIEW -> APPROVED
        ), types);
        assertEquals(RequestStatus.APPROVED, f.events.get(f.events.size() - 1).to());
    }

    @Test
    void notifiersTellTheRightPeople() {
        List<String> messages = new ArrayList<>();
        Request r = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        r.attach(new RequesterNotifier(messages::add));
        r.attach(new ApproverNotifier(messages::add));

        f.service.submit(r.id(), f.elif);
        assertTrue(messages.stream().anyMatch(m -> m.contains("Elif Kaya") && m.contains("IN_REVIEW")));
        assertTrue(messages.stream().anyMatch(m -> m.contains("Selin Kara") && m.contains("waiting for your approval")));

        f.service.approve(r.id(), f.selin, null);
        assertTrue(messages.stream().anyMatch(m -> m.contains("Elif Kaya") && m.contains("APPROVED")));
    }

    @Test
    void detachedObserverStopsReceiving() {
        List<RequestEvent> local = new ArrayList<>();
        Request r = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        com.cafechain.approval.observer.RequestObserver observer = local::add;
        r.attach(observer);
        f.service.submit(r.id(), f.elif);
        int received = local.size();
        r.detach(observer);
        f.service.approve(r.id(), f.selin, null);
        assertEquals(received, local.size());
    }
}
