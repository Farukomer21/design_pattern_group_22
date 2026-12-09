package com.cafechain.approval.demo;

import com.cafechain.approval.domain.Person;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.service.WorkflowService;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fills a fresh system with requests in every interesting state, so the GUI opens with something to
 * look at: inboxes with pending approvals, approved, rejected and draft requests, and a campaign that
 * expires when the clock is moved forward two days.
 *
 * <p>Everything goes through the normal {@link WorkflowService} calls, so the requests have real
 * histories and the observers see every step.
 */
public final class MockDataSeeder {

    private MockDataSeeder() {
    }

    public static void seed(WorkflowService service) {
        Person elif = person(service, "elif");
        Person deniz = person(service, "deniz");
        Person mert = person(service, "mert");
        Person selin = person(service, "selin");
        Person kerem = person(service, "kerem");
        Person ada = person(service, "ada");
        LocalDate today = service.today();

        // Elif (Lara)
        Request beans = service.createFoodRequest(elif, "coffee beans", 20, "kg", tl("3000"));
        service.submit(beans.id(), elif);
        service.approve(beans.id(), selin, "Regular monthly order");

        Request cups = service.createTablewareRequest(elif, "latte cups", 120, tl("8000"));
        service.submit(cups.id(), elif);
        service.approve(cups.id(), selin, "Half of the old cups are chipped"); // now waiting for HQ Tableware

        Request barista = service.createHiringRequest(elif, "Zeynep Acar", "barista", 10, tl("75000"),
                "Latte art champion");
        service.submit(barista.id(), elif);                            // raised to LARGE, waiting for Selin

        Request combo = service.createCampaignRequest(elif, "Americano + Souffle combo",
                "Combo for winter evenings", today, today.plusDays(1), 15);
        service.submit(combo.id(), elif);
        service.approve(combo.id(), selin, null);
        service.approve(combo.id(), ada, null);                        // approved, expires in 2 days

        service.createMenuItemRequest(elif, "Lara lemon tart", tl("140"), "Recipe from a local bakery"); // draft

        // Deniz (Konyaalti)
        Request espresso = service.createMaintenanceRequest(deniz, "espresso machine", "pump leaking", tl("8000"));
        service.submit(espresso.id(), deniz);                          // waiting for Selin

        Request flour = service.createFoodRequest(deniz, "flour", 80, "kg", tl("4000"));
        service.submit(flour.id(), deniz);                             // rejected by FoodQuantityRule

        Request leave = service.createLeaveRequest(deniz, "Ali Yurt", today.plusDays(1), today.plusDays(2),
                "Family visit");
        service.submit(leave.id(), deniz);                             // waiting for Selin

        Request opening = service.createCampaignRequest(deniz, "Grand opening", "Half price week",
                today, today.plusDays(7), 50);
        service.submit(opening.id(), deniz);                           // rejected by CampaignDiscountRule

        // Mert (Alsancak)
        Request special = service.createSpecialRequest(mert, "Izmir-themed cups for the region",
                "Limited design cups for Aegean cafes", tl("60000"));
        service.submit(special.id(), mert);                            // waiting for Kerem to route it

        Request bigOrder = service.createFoodRequest(mert, "coffee beans", 45, "kg", tl("30000"));
        service.submit(bigOrder.id(), mert);                           // LARGE, waiting for Kerem

        Request glasses = service.createTablewareRequest(mert, "tea glasses", 100, tl("4000"));
        service.submit(glasses.id(), mert);
        service.approve(glasses.id(), kerem, null);
    }

    private static Person person(WorkflowService service, String id) {
        return service.organization().findPerson(id)
                .orElseThrow(() -> new IllegalStateException("Demo person missing: " + id));
    }

    private static BigDecimal tl(String amount) {
        return new BigDecimal(amount);
    }
}
