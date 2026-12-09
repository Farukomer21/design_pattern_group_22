package com.cafechain.approval;

import com.cafechain.approval.exception.IllegalTransitionException;
import com.cafechain.approval.exception.NotAuthorizedException;
import com.cafechain.approval.request.CampaignRequest;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;
import org.junit.jupiter.api.Test;

import static com.cafechain.approval.TestFixture.tl;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StateTest {

    private final TestFixture f = new TestFixture();

    @Test
    void draftCannotBeApproved() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        assertThrows(IllegalTransitionException.class, () -> f.service.approve(r.id(), f.selin, null));
        assertEquals(RequestStatus.DRAFT, r.status());
    }

    @Test
    void approvedRequestCannotBeApprovedOrCancelledAgain() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        f.service.submit(r.id(), f.elif);
        f.service.approve(r.id(), f.selin, null);
        assertEquals(RequestStatus.APPROVED, r.status());
        assertThrows(IllegalTransitionException.class, () -> f.service.approve(r.id(), f.selin, null));
        assertThrows(IllegalTransitionException.class, () -> f.service.cancel(r.id(), f.elif));
    }

    @Test
    void rejectedIsFinal() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        f.service.submit(r.id(), f.elif);
        f.service.reject(r.id(), f.selin, "Not needed");
        assertEquals(RequestStatus.REJECTED, r.status());
        assertThrows(IllegalTransitionException.class, () -> f.service.submit(r.id(), f.elif));
        assertThrows(IllegalTransitionException.class, () -> f.service.reopen(r.id(), f.elif));
    }

    @Test
    void onlyTheRequesterCanCancel() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        f.service.submit(r.id(), f.elif);
        assertThrows(NotAuthorizedException.class, () -> f.service.cancel(r.id(), f.deniz));
        f.service.cancel(r.id(), f.elif);
        assertEquals(RequestStatus.CANCELLED, r.status());
        assertEquals("CANCELLED", r.history().get(r.history().size() - 1).to().name());
    }

    @Test
    void onlyCampaignsExpireAndExpiredCampaignsCanBeReopenedAndEdited() {
        Request food = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        f.service.submit(food.id(), f.elif);
        f.service.approve(food.id(), f.selin, null);
        assertThrows(IllegalTransitionException.class, food::expire);

        CampaignRequest c = f.service.createCampaignRequest(f.elif, "Combo", "", f.service.today(),
                f.service.today().plusDays(1), 5);
        f.service.submit(c.id(), f.elif);
        f.service.approve(c.id(), f.selin, null);
        assertThrows(IllegalTransitionException.class,
                () -> f.service.rescheduleCampaign(c.id(), f.elif, f.service.today(), f.service.today().plusDays(9)));

        f.service.advanceDays(2);
        assertEquals(RequestStatus.EXPIRED, c.status());
        f.service.reopen(c.id(), f.elif);
        assertEquals(RequestStatus.DRAFT, c.status());
        f.service.rescheduleCampaign(c.id(), f.elif, f.service.today(), f.service.today().plusDays(9));
        f.service.submit(c.id(), f.elif);
        assertEquals(RequestStatus.IN_REVIEW, c.status());
    }

    @Test
    void historyTracksEveryTransition() {
        Request r = f.service.createFoodRequest(f.elif, "beans", 10, "kg", tl("1000"));
        f.service.submit(r.id(), f.elif);
        f.service.approve(r.id(), f.selin, null);
        assertEquals(4, r.history().size()); // created, submitted, in review, approved
        assertEquals(RequestStatus.APPROVED, r.history().get(3).to());
    }
}
