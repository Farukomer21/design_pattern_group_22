package com.cafechain.approval.cli;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Organization;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.exception.WorkflowException;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.service.WorkflowService;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Scripted demo. Each scenario puts one or more patterns in the spotlight; the LOG and NOTIFY lines
 * printed between the steps come from the observers.
 */
public final class ScenarioRunner {

    private final WorkflowService service;
    private final PrintStream out;
    private final RequestPrinter printer;

    private final Person elif;
    private final Person deniz;
    private final Person mert;
    private final Person selin;
    private final Person kerem;
    private final Person ece;
    private final Person burak;
    private final Person can;
    private final Person nil;
    private final Person ada;
    private final Person okan;

    public ScenarioRunner(WorkflowService service, PrintStream out) {
        this.service = service;
        this.out = out;
        this.printer = new RequestPrinter(out);
        Organization org = service.organization();
        elif = person(org, "elif");
        deniz = person(org, "deniz");
        mert = person(org, "mert");
        selin = person(org, "selin");
        kerem = person(org, "kerem");
        ece = person(org, "ece");
        burak = person(org, "burak");
        can = person(org, "can");
        nil = person(org, "nil");
        ada = person(org, "ada");
        okan = person(org, "okan");
    }

    public void runAll() {
        out.println("=====================================================================");
        out.println(" CAFE CHAIN APPROVAL WORKFLOW - scripted scenarios (today: " + service.today() + ")");
        out.println("=====================================================================");
        smallFoodOrder();
        ruleChainRejections();
        largeTablewareOrder();
        hiringWithLevelRaise();
        stateGuards();
        leaveAndMenuSkipRules();
        specialRequestsAndQuota();
        campaignExpiry();

        title(9, "Summary", "every request created by the scenarios");
        printer.table(service.allRequests());
        out.println();
        out.println("Scenarios finished. Business date is now " + service.today() + ".");
    }

    // ------------------------------------------------------------------

    private void smallFoodOrder() {
        title(1, "Template Method + Chain of Responsibility",
                "a SMALL food order only needs the regional manager");
        Request beans = service.createFoodRequest(elif, "coffee beans", 20, "kg", money("3000"));
        step("Elif submits it (template: validate -> submit -> level -> rules -> review)");
        service.submit(beans.id(), elif);
        step("Selin, the regional manager, approves");
        service.approve(beans.id(), selin, "Regular monthly order");
        result(beans);
    }

    private void ruleChainRejections() {
        title(2, "Chain of Responsibility (rule chain)",
                "the first rule a request breaks rejects it with its own message");
        Request flour = service.createFoodRequest(elif, "flour", 80, "kg", money("4000"));
        step("80 kg flour: passes MaxAmountRule, stopped by FoodQuantityRule (max 50 per item)");
        service.submit(flour.id(), elif);
        result(flour);

        Request chocolate = service.createFoodRequest(elif, "chocolate", 30, "kg", money("120000"));
        step("120,000 TL chocolate: stopped by the first link, MaxAmountRule; later rules never run");
        service.submit(chocolate.id(), elif);
        result(chocolate);
    }

    private void largeTablewareOrder() {
        title(3, "Chain of Responsibility (approval chain) + Observer",
                "a LARGE order passes regional manager -> HQ category manager -> director");
        Request cups = service.createTablewareRequest(deniz, "porcelain cups", 150, money("30000"));
        service.submit(cups.id(), deniz);
        step("Each approval passes the request on; observers notify the next approver");
        service.approve(cups.id(), selin, null);
        service.approve(cups.id(), burak, "Supplier contract price");
        service.approve(cups.id(), okan, null);
        result(cups);

        Request plates = service.createTablewareRequest(deniz, "dessert plates", 80, money("6000"));
        step("80 more pieces the same month: 150 + 80 > 200, TablewareMonthlyLimitRule rejects");
        service.submit(plates.id(), deniz);
        result(plates);
    }

    private void hiringWithLevelRaise() {
        title(4, "Chain of Responsibility (a rule raises the level)",
                "hiring starts at MEDIUM; the salary rule can raise or reject it");
        Request barista = service.createHiringRequest(elif, "Zeynep Acar", "barista", 10,
                money("75000"), "Latte art champion");
        step("75,000 TL for a barista with 10 years: 1.67x the reference 45,000 -> MEDIUM becomes LARGE");
        service.submit(barista.id(), elif);
        service.approve(barista.id(), selin, null);
        service.approve(barista.id(), nil, "Justification accepted");
        service.approve(barista.id(), okan, null);
        result(barista);

        Request cashier = service.createHiringRequest(mert, "Arda Uslu", "cashier", 2, money("100000"), null);
        step("100,000 TL for a cashier with 2 years: more than 3x the reference -> rejected");
        service.submit(cashier.id(), mert);
        result(cashier);
    }

    private void stateGuards() {
        title(5, "State", "each state only allows its own transitions");
        Request broken = service.createFoodRequest(deniz, " ", 10, "kg", money("500"));
        attempt("Submitting a draft without an item name: validation fails, it stays DRAFT",
                () -> service.submit(broken.id(), deniz));
        result(broken);

        Request grinder = service.createMaintenanceRequest(deniz, "coffee grinder", "burrs worn out", money("2000"));
        service.submit(grinder.id(), deniz);
        service.approve(grinder.id(), selin, null);
        attempt("Approving the already APPROVED grinder request again",
                () -> service.approve(grinder.id(), selin, null));
        Request grinderAgain = service.createMaintenanceRequest(deniz, "Coffee Grinder", "noise", money("1500"));
        step("Second maintenance request for the same grinder this month: MaintenanceFrequencyRule rejects");
        service.submit(grinderAgain.id(), deniz);
        result(grinderAgain);

        Request espresso = service.createMaintenanceRequest(deniz, "espresso machine", "pump leaking", money("8000"));
        service.submit(espresso.id(), deniz);
        attempt("Ece (HQ Food) tries to approve a request that is waiting for Selin",
                () -> service.approve(espresso.id(), ece, null));
        service.approve(espresso.id(), selin, null);
        step("Now it waits for Can (HQ Maintenance); Deniz cancels it");
        service.cancel(espresso.id(), deniz);
        attempt("Can tries to approve the CANCELLED request", () -> service.approve(espresso.id(), can, null));
        result(espresso);
    }

    private void leaveAndMenuSkipRules() {
        title(6, "Template Method (hook)", "leave and menu requests skip the rule chain");
        LocalDate tomorrow = service.today().plusDays(1);
        Request leave = service.createLeaveRequest(elif, "Ali Yurt", tomorrow, tomorrow.plusDays(1), "Family visit");
        step("2-day leave opened by the cafe manager for an employee: SMALL");
        service.submit(leave.id(), elif);
        service.approve(leave.id(), selin, null);
        result(leave);

        Request menu = service.createMenuItemRequest(deniz, "Konyaalti orange cake", money("120"), "Local recipe");
        step("Local product for the menu: always MEDIUM, goes to HQ Marketing after the regional manager");
        service.submit(menu.id(), deniz);
        service.approve(menu.id(), selin, null);
        service.approve(menu.id(), ada, null);
        result(menu);
    }

    private void specialRequestsAndQuota() {
        title(7, "Special requests", "always LARGE, no rules, routed by the regional manager, 3 per month");
        Request cups = service.createSpecialRequest(mert, "Izmir-themed cups for the region",
                "Limited design cups for Aegean cafes", money("60000"));
        Request awning = service.createSpecialRequest(mert, "New terrace awning", "Old one torn", money("40000"));
        Request music = service.createSpecialRequest(mert, "Live music permit", "Weekend events", null);
        service.submit(cups.id(), mert);
        service.submit(awning.id(), mert);
        service.submit(music.id(), mert);
        step("Mert has used " + (3 - service.remainingSpecialRequests(mert)) + " of 3 rights");
        attempt("A fourth special request this month cannot even be opened",
                () -> service.createSpecialRequest(mert, "Neon sign", "Brand refresh", null));

        attempt("Kerem approves without choosing an HQ department",
                () -> service.approve(cups.id(), kerem, null));
        step("Kerem routes the cups to HQ Tableware; then the department manager and the director approve");
        service.approveAndRoute(cups.id(), kerem, Department.TABLEWARE, "Good for regional branding");
        service.approve(cups.id(), burak, null);
        service.approve(cups.id(), okan, null);
        result(cups);

        step("Kerem sends the awning back: rejected, but the right is still used");
        service.reject(awning.id(), kerem, "Not special - open a maintenance request");
        result(awning);
        out.println("  Remaining special requests for Mert: " + service.remainingSpecialRequests(mert)
                + " (renew on " + service.nextQuotaRenewal() + ")");
    }

    private void campaignExpiry() {
        title(8, "State + Observer over time", "an approved campaign expires after its end date");
        LocalDate today = service.today();
        Request combo = service.createCampaignRequest(elif, "Americano + Souffle combo",
                "Combo menu for winter evenings", today, today.plusDays(2), 15);
        step("15% discount: MEDIUM");
        service.submit(combo.id(), elif);
        service.approve(combo.id(), selin, null);
        service.approve(combo.id(), ada, null);
        result(combo);

        step("Three days pass; the end-of-day check expires the campaign after its end date");
        service.advanceDays(3);
        result(combo);

        step("Elif reopens it, sets new dates and submits it again");
        service.reopen(combo.id(), elif);
        service.rescheduleCampaign(combo.id(), elif, service.today(), service.today().plusDays(30));
        service.submit(combo.id(), elif);
        result(combo);

        Request bigDiscount = service.createCampaignRequest(deniz, "Grand opening", "Half price week",
                service.today(), service.today().plusDays(7), 50);
        step("50% discount: CampaignDiscountRule rejects (max 40%)");
        service.submit(bigDiscount.id(), deniz);
        result(bigDiscount);
    }

    // ------------------------------------------------------------------

    private void title(int number, String pattern, String description) {
        out.println();
        out.println("---------------------------------------------------------------------");
        out.println(" SCENARIO " + number + " | " + pattern);
        out.println(" " + description);
        out.println("---------------------------------------------------------------------");
    }

    private void step(String description) {
        out.println();
        out.println("  >> " + description);
    }

    private void attempt(String description, Runnable action) {
        step(description);
        try {
            action.run();
            out.println("  (allowed)");
        } catch (WorkflowException e) {
            out.println("  BLOCKED: " + e.getMessage());
        }
    }

    private void result(Request request) {
        out.println("  => " + request.toString()
                + (request.level() == null ? "" : " | level " + request.level())
                + request.currentApprover().map(p -> " | waiting for " + p.name()).orElse("")
                + request.closingReason().map(r -> " | reason: " + r).orElse(""));
    }

    private static Person person(Organization org, String id) {
        return org.findPerson(id).orElseThrow(() -> new IllegalStateException("Demo person missing: " + id));
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
