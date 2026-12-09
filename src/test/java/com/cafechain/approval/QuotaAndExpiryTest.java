package com.cafechain.approval;

import com.cafechain.approval.exception.QuotaExceededException;
import com.cafechain.approval.request.CampaignRequest;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuotaAndExpiryTest {

    private final TestFixture f = new TestFixture();

    private Request special(String title) {
        Request r = f.service.createSpecialRequest(f.mert, title, "reason", null);
        f.service.submit(r.id(), f.mert);
        return r;
    }

    @Test
    void threeSpecialRequestsPerMonthEvenIfRejected() {
        Request first = special("one");
        f.service.reject(first.id(), f.kerem, "No");
        special("two");
        special("three");
        assertEquals(0, f.service.remainingSpecialRequests(f.mert));

        QuotaExceededException e = assertThrows(QuotaExceededException.class,
                () -> f.service.createSpecialRequest(f.mert, "four", "reason", null));
        assertEquals(LocalDate.of(2027, 1, 1), e.renewsOn());
    }

    @Test
    void quotaRenewsOnTheFirstOfTheMonth() {
        special("one");
        special("two");
        special("three");
        f.service.advanceDays(25); // 2026-12-07 -> 2027-01-01
        assertEquals(3, f.service.remainingSpecialRequests(f.mert));
    }

    @Test
    void draftsDoNotUseTheQuota() {
        f.service.createSpecialRequest(f.mert, "draft only", "reason", null);
        assertEquals(3, f.service.remainingSpecialRequests(f.mert));
    }

    @Test
    void approvedCampaignExpiresAtTheEndOfItsLastDay() {
        CampaignRequest c = f.service.createCampaignRequest(f.elif, "Combo", "", f.service.today(),
                f.service.today().plusDays(1), 5);
        f.service.submit(c.id(), f.elif);
        f.service.approve(c.id(), f.selin, null);

        f.service.advanceDays(1); // end of day 1: still running
        assertEquals(RequestStatus.APPROVED, c.status());
        f.service.advanceDays(1); // end of its last day
        assertEquals(RequestStatus.EXPIRED, c.status());
    }

    @Test
    void campaignWaitingForApprovalDoesNotExpireUntilApproved() {
        CampaignRequest c = f.service.createCampaignRequest(f.elif, "Combo", "", f.service.today(),
                f.service.today().plusDays(1), 20);
        f.service.submit(c.id(), f.elif);
        f.service.advanceDays(5);
        assertEquals(RequestStatus.IN_REVIEW, c.status());

        f.service.approve(c.id(), f.selin, null);
        f.service.approve(c.id(), f.ada, null);
        assertEquals(RequestStatus.APPROVED, c.status());
        f.service.runEndOfDayCheck();
        assertEquals(RequestStatus.EXPIRED, c.status());
    }
}
