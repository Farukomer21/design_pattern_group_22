package com.cafechain.approval;

import com.cafechain.approval.domain.Level;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;
import org.junit.jupiter.api.Test;

import static com.cafechain.approval.TestFixture.tl;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleChainTest {

    private final TestFixture f = new TestFixture();

    @Test
    void firstBrokenRuleRejectsWithItsOwnMessage() {
        // Breaks both MaxAmountRule (first link) and FoodQuantityRule (second link).
        Request r = f.service.createFoodRequest(f.elif, "flour", 80, "kg", tl("150000"));
        f.service.submit(r.id(), f.elif);
        assertEquals(RequestStatus.REJECTED, r.status());
        assertTrue(r.closingReason().orElseThrow().startsWith("MaxAmountRule"));
    }

    @Test
    void foodQuantityRuleRejects() {
        Request r = f.service.createFoodRequest(f.elif, "flour", 51, "kg", tl("3000"));
        f.service.submit(r.id(), f.elif);
        assertTrue(r.closingReason().orElseThrow().startsWith("FoodQuantityRule"));
    }

    @Test
    void tablewareMonthlyLimitCountsEarlierRequestsOfTheSameCafeOnly() {
        Request first = f.service.createTablewareRequest(f.deniz, "cups", 150, tl("3000"));
        f.service.submit(first.id(), f.deniz);
        Request otherCafe = f.service.createTablewareRequest(f.elif, "cups", 150, tl("3000"));
        f.service.submit(otherCafe.id(), f.elif);
        assertEquals(RequestStatus.IN_REVIEW, otherCafe.status());

        Request second = f.service.createTablewareRequest(f.deniz, "plates", 60, tl("2000"));
        f.service.submit(second.id(), f.deniz);
        assertTrue(second.closingReason().orElseThrow().startsWith("TablewareMonthlyLimitRule"));
    }

    @Test
    void tablewareLimitResetsNextMonth() {
        Request first = f.service.createTablewareRequest(f.deniz, "cups", 150, tl("3000"));
        f.service.submit(first.id(), f.deniz);
        f.service.advanceDays(30); // 2026-12-07 -> 2027-01-06
        Request second = f.service.createTablewareRequest(f.deniz, "plates", 60, tl("2000"));
        f.service.submit(second.id(), f.deniz);
        assertEquals(RequestStatus.IN_REVIEW, second.status());
    }

    @Test
    void salaryAboveOneAndAHalfTimesRaisesTheLevel() {
        // reference for a barista with 10 years = 45,000
        Request r = f.service.createHiringRequest(f.elif, "Zeynep", "barista", 10, tl("70000"), null);
        f.service.submit(r.id(), f.elif);
        assertEquals(Level.LARGE, r.level());
        assertEquals(1, r.levelUpReasons().size());
        assertEquals(RequestStatus.IN_REVIEW, r.status());
    }

    @Test
    void salaryAboveThreeTimesIsRejected() {
        Request r = f.service.createHiringRequest(f.elif, "Zeynep", "barista", 10, tl("136000"), null);
        f.service.submit(r.id(), f.elif);
        assertTrue(r.closingReason().orElseThrow().startsWith("SalaryRule"));
    }

    @Test
    void normalSalaryKeepsTheDefaultMediumLevel() {
        Request r = f.service.createHiringRequest(f.elif, "Zeynep", "barista", 10, tl("45000"), null);
        f.service.submit(r.id(), f.elif);
        assertEquals(Level.MEDIUM, r.level());
        assertTrue(r.levelUpReasons().isEmpty());
    }

    @Test
    void sameEquipmentOnlyOncePerMonth() {
        Request first = f.service.createMaintenanceRequest(f.deniz, "Grinder", "worn", tl("1000"));
        f.service.submit(first.id(), f.deniz);
        Request second = f.service.createMaintenanceRequest(f.deniz, " grinder ", "noise", tl("1000"));
        f.service.submit(second.id(), f.deniz);
        assertTrue(second.closingReason().orElseThrow().startsWith("MaintenanceFrequencyRule"));
    }

    @Test
    void campaignDiscountAndDateRules() {
        Request tooMuch = f.service.createCampaignRequest(f.elif, "Big", "", f.service.today(),
                f.service.today().plusDays(5), 41);
        f.service.submit(tooMuch.id(), f.elif);
        assertTrue(tooMuch.closingReason().orElseThrow().startsWith("CampaignDiscountRule"));

        Request backwards = f.service.createCampaignRequest(f.elif, "Odd", "", f.service.today().plusDays(5),
                f.service.today(), 10);
        f.service.submit(backwards.id(), f.elif);
        assertTrue(backwards.closingReason().orElseThrow().startsWith("CampaignDateRule"));
    }
}
