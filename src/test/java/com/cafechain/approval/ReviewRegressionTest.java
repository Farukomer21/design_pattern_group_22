package com.cafechain.approval;

import com.cafechain.approval.cli.RequestPrinter;
import com.cafechain.approval.domain.Level;
import com.cafechain.approval.domain.Money;
import com.cafechain.approval.exception.ValidationException;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.LocalDate;
import java.util.List;

import static com.cafechain.approval.TestFixture.tl;
import static org.junit.jupiter.api.Assertions.*;

class ReviewRegressionTest {

    private final TestFixture f = new TestFixture();

    @Test
    void englishAndTurkishMoneyPreserveCentsAndGrouping() {
        for (String input : List.of("12,345.50", "12.345,50", "12345.50", "12345,50")) {
            assertEquals(tl("12345.50"), Money.parse(input));
        }
        assertEquals(tl("125.50"), Money.parse("125,50"));
        assertEquals(tl("5000"), Money.parse("5,000"));
        assertThrows(IllegalArgumentException.class, () -> Money.parse("12,34,5"));
    }

    @Test
    void salaryThresholdsCompareTheExactOffer() {
        assertEquals(Level.MEDIUM, hire("45000").level());
        assertEquals(Level.LARGE, hire("45000.01").level());
        assertEquals(RequestStatus.IN_REVIEW, hire("90000").status());
        assertEquals(RequestStatus.REJECTED, hire("90000.01").status());
    }

    private Request hire(String offer) {
        Request request = f.service.createHiringRequest(f.elif, "Candidate", "barista", 0, tl(offer), "Training experience");
        return f.service.submit(request.id(), f.elif);
    }

    @Test
    void approversCanReadTheReasonsEnteredOnTheForm() {
        LocalDate today = f.service.today();
        assertDetails(hire("30000"), "Training experience");
        assertDetails(f.service.createLeaveRequest(f.elif, "Employee", today, today, "Family visit"), "Family visit");
        assertDetails(f.service.createSpecialRequest(f.elif, "Order", "Festival edition", null), "Festival edition");
        assertDetails(f.service.createCampaignRequest(f.elif, "Combo", "Winter promotion", today, today.plusDays(2), 5),
                "Winter promotion");
        assertDetails(f.service.createMenuItemRequest(f.elif, "Cake", tl("120"), "Local recipe"), "Local recipe");
    }

    private void assertDetails(Request request, String expected) {
        var output = new ByteArrayOutputStream();
        try (var stream = new PrintStream(output)) {
            new RequestPrinter(stream).details(request);
        }
        assertTrue(output.toString().contains(expected));
    }

    @Test
    void failedRenewalPreservesLastRoundAndCanBeRetried() {
        LocalDate start = f.service.today();
        var campaign = f.service.createCampaignRequest(f.elif, "Combo", "Relaunch", start, start.plusDays(1), 5);
        f.service.submit(campaign.id(), f.elif);
        f.service.approve(campaign.id(), f.selin, "First round");
        f.service.advanceDays(2);
        LocalDate today = f.service.today();
        var history = List.copyOf(campaign.history());
        var approvals = List.copyOf(campaign.approvals());
        int eventCount = f.events.size();
        assertThrows(ValidationException.class,
                () -> f.service.renewCampaign(campaign.id(), f.elif, today, today.minusDays(1), 8, true));
        assertThrows(ValidationException.class,
                () -> f.service.renewCampaign(campaign.id(), f.elif, today, today.plusDays(5), 41, true));
        assertEquals(RequestStatus.EXPIRED, campaign.status());
        assertEquals(start, campaign.startDate());
        assertEquals(history, campaign.history());
        assertEquals(approvals, campaign.approvals());
        assertEquals(eventCount, f.events.size());

        f.service.renewCampaign(campaign.id(), f.elif, today, today.plusDays(5), 15, true);
        assertEquals(RequestStatus.IN_REVIEW, campaign.status());
        assertEquals(Level.MEDIUM, campaign.level());
        assertTrue(campaign.approvals().isEmpty());
    }

    @Test
    void purchaseCapAppliesToPurchasesAndSpecialEstimatesGoToHumanReview() {
        var purchase = f.service.createFoodRequest(f.elif, "Beans", 20, "kg", tl("100000.01"));
        assertEquals(RequestStatus.REJECTED, f.service.submit(purchase.id(), f.elif).status());
        var special = f.service.createSpecialRequest(f.elif, "Terrace", "Festival seating", tl("120000"));
        assertEquals(RequestStatus.IN_REVIEW, f.service.submit(special.id(), f.elif).status());
        assertEquals(Level.LARGE, special.level());
    }

    @Test
    void tablewareQuantitiesCannotOverflowTheMonthlyTotal() {
        var first = f.service.createTablewareRequest(f.elif, "Cup", 10, tl("500"));
        f.service.submit(first.id(), f.elif);
        var next = f.service.createTablewareRequest(f.elif, "Plate", Integer.MAX_VALUE, tl("500"));
        assertEquals(RequestStatus.REJECTED, f.service.submit(next.id(), f.elif).status());
    }
}
