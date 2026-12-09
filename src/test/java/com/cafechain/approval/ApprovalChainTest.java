package com.cafechain.approval;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.exception.NotAuthorizedException;
import com.cafechain.approval.exception.ValidationException;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;
import org.junit.jupiter.api.Test;

import static com.cafechain.approval.TestFixture.tl;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ApprovalChainTest {

    private final TestFixture f = new TestFixture();

    private Person waitingFor(Request r) {
        return r.currentApprover().orElseThrow();
    }

    @Test
    void smallNeedsOnlyTheRegionalManager() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        f.service.submit(r.id(), f.elif);
        assertEquals(f.selin, waitingFor(r));
        f.service.approve(r.id(), f.selin, null);
        assertEquals(RequestStatus.APPROVED, r.status());
    }

    @Test
    void mediumAddsTheCategoryManagerOfTheRightDepartment() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 40, "kg", tl("10000"));
        f.service.submit(r.id(), f.elif);
        f.service.approve(r.id(), f.selin, null);
        assertEquals(f.ece, waitingFor(r));
        f.service.approve(r.id(), f.ece, null);
        assertEquals(RequestStatus.APPROVED, r.status());
    }

    @Test
    void largeGoesThroughThreeApprovers() {
        Request r = f.service.createTablewareRequest(f.deniz, "cups", 100, tl("30000"));
        f.service.submit(r.id(), f.deniz);
        f.service.approve(r.id(), f.selin, null);
        assertEquals(f.burak, waitingFor(r));
        f.service.approve(r.id(), f.burak, null);
        assertEquals(f.okan, waitingFor(r));
        f.service.approve(r.id(), f.okan, null);
        assertEquals(RequestStatus.APPROVED, r.status());
    }

    @Test
    void regionalManagerDependsOnTheCafesRegion() {
        Request r = f.service.createFoodRequest(f.mert, "beans", 10, "kg", tl("1000"));
        f.service.submit(r.id(), f.mert);
        assertEquals(f.kerem, waitingFor(r));
    }

    @Test
    void onlyTheCurrentApproverCanDecide() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 40, "kg", tl("10000"));
        f.service.submit(r.id(), f.elif);
        assertThrows(NotAuthorizedException.class, () -> f.service.approve(r.id(), f.ece, null));
        assertThrows(NotAuthorizedException.class, () -> f.service.reject(r.id(), f.kerem, "no"));
    }

    @Test
    void notesTravelWithTheRequestToTheNextApprovers() {
        java.util.List<String> messages = new java.util.ArrayList<>();
        Request r = f.service.createTablewareRequest(f.deniz, "cups", 100, tl("30000"));
        r.attach(new com.cafechain.approval.observer.ApproverNotifier(messages::add));
        f.service.submit(r.id(), f.deniz);
        f.service.approve(r.id(), f.selin, "Old cups are broken");
        f.service.approve(r.id(), f.burak, "Supplier price is fine");

        assertEquals(2, r.approvals().size());
        assertEquals("Old cups are broken", r.approvals().get(0).note());
        assertEquals(f.selin, r.approvals().get(0).approver());
        String toDirector = messages.get(messages.size() - 1);
        org.junit.jupiter.api.Assertions.assertTrue(toDirector.startsWith("NOTIFY  -> Okan Aras")
                && toDirector.contains("Old cups are broken") && toDirector.contains("Supplier price is fine"));
    }

    @Test
    void rejectionNeedsAReason() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        f.service.submit(r.id(), f.elif);
        assertThrows(ValidationException.class, () -> f.service.reject(r.id(), f.selin, " "));
        assertEquals(RequestStatus.IN_REVIEW, r.status());
    }

    @Test
    void specialRequestIsRoutedByTheRegionalManager() {
        Request r = f.service.createSpecialRequest(f.mert, "Regional cups", "Izmir design", tl("50000"));
        f.service.submit(r.id(), f.mert);
        assertThrows(ValidationException.class, () -> f.service.approve(r.id(), f.kerem, null));
        assertEquals(f.kerem, waitingFor(r)); // nothing changed

        f.service.approveAndRoute(r.id(), f.kerem, Department.MARKETING, null);
        assertEquals(f.ada, waitingFor(r));
        f.service.approve(r.id(), f.ada, null);
        assertEquals(f.okan, waitingFor(r));
        f.service.approve(r.id(), f.okan, null);
        assertEquals(RequestStatus.APPROVED, r.status());
    }
}
