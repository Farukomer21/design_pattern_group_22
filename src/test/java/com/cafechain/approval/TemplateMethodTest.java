package com.cafechain.approval;

import com.cafechain.approval.domain.Level;
import com.cafechain.approval.exception.NotAuthorizedException;
import com.cafechain.approval.exception.ValidationException;
import com.cafechain.approval.observer.EventType;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;
import org.junit.jupiter.api.Test;

import static com.cafechain.approval.TestFixture.tl;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TemplateMethodTest {

    private final TestFixture f = new TestFixture();

    @Test
    void invalidRequestStaysDraft() {
        Request r = f.service.createFoodRequest(f.elif, "", 10, "kg", tl("1000"));
        assertThrows(ValidationException.class, () -> f.service.submit(r.id(), f.elif));
        assertEquals(RequestStatus.DRAFT, r.status());
    }

    @Test
    void someoneElseCannotSubmitMyDraft() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        assertThrows(NotAuthorizedException.class, () -> f.service.submit(r.id(), f.deniz));
    }

    @Test
    void onlyCafeManagersOpenRequests() {
        assertThrows(NotAuthorizedException.class,
                () -> f.service.createFoodRequest(f.selin, "beans", 10, "kg", tl("1000")));
    }

    @Test
    void leaveLevelComesFromDaysAndSkipsTheRuleChain() {
        Request r = f.service.createLeaveRequest(f.elif, "Ali", f.service.today().plusDays(1),
                f.service.today().plusDays(10), "Holiday");
        f.service.submit(r.id(), f.elif);
        assertEquals(Level.LARGE, r.level());
        assertEquals(RequestStatus.IN_REVIEW, r.status());
    }

    @Test
    void leaveCannotStartInThePast() {
        Request r = f.service.createLeaveRequest(f.elif, "Ali", f.service.today().minusDays(1),
                f.service.today().plusDays(1), "Late");
        assertThrows(ValidationException.class, () -> f.service.submit(r.id(), f.elif));
    }

    @Test
    void hiringStartsMediumAndSpecialStartsLarge() {
        Request hiring = f.service.createHiringRequest(f.elif, "Ali", "cook", 3, tl("40000"), null);
        f.service.submit(hiring.id(), f.elif);
        assertEquals(Level.MEDIUM, hiring.level());

        Request special = f.service.createSpecialRequest(f.elif, "Mural", "Local artist", null);
        f.service.submit(special.id(), f.elif);
        assertEquals(Level.LARGE, special.level());
    }

    @Test
    void approvalHookRunsAfterFinalApproval() {
        Request r = f.service.createMenuItemRequest(f.deniz, "Orange cake", tl("120"), "Local");
        f.service.submit(r.id(), f.deniz);
        f.service.approve(r.id(), f.selin, null);
        long notesBefore = f.events.stream().filter(e -> e.type() == EventType.NOTE).count();
        f.service.approve(r.id(), f.ada, null);
        long notesAfter = f.events.stream().filter(e -> e.type() == EventType.NOTE).count();
        assertEquals(notesBefore + 1, notesAfter);
    }
}
