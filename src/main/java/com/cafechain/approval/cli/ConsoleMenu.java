package com.cafechain.approval.cli;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.domain.Money;
import com.cafechain.approval.domain.Role;
import com.cafechain.approval.exception.WorkflowException;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestType;
import com.cafechain.approval.request.SpecialRequest;
import com.cafechain.approval.service.WorkflowService;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive command line interface. Lets anyone try the workflow with their own parameters,
 * switching between the demo people to play each role.
 */
public final class ConsoleMenu {

    private final WorkflowService service;
    private final Scanner in;
    private final PrintStream out;
    private final RequestPrinter printer;
    private Person user;

    public ConsoleMenu(WorkflowService service, Scanner in, PrintStream out) {
        this.service = service;
        this.in = in;
        this.out = out;
        this.printer = new RequestPrinter(out);
        this.user = service.organization().peopleWithRole(Role.CAFE_MANAGER).get(0);
    }

    public void run() {
        out.println();
        out.println("=====================================================================");
        out.println(" INTERACTIVE MENU - try the workflow with your own parameters");
        out.println("=====================================================================");
        try {
            while (true) {
                printMenu();
                String choice = ask("Choose");
                if (choice.equals("0")) {
                    out.println("Bye.");
                    return;
                }
                try {
                    handle(choice);
                } catch (WorkflowException | IllegalArgumentException | IllegalStateException
                         | DateTimeParseException e) {
                    out.println("  !! " + e.getMessage());
                }
            }
        } catch (EndOfInput e) {
            out.println();
            out.println("Input closed. Bye.");
        }
    }

    private void printMenu() {
        out.println();
        out.println("Today: " + service.today() + " | You are: " + user);
        out.println("  1) Switch user                 8) My requests (track status)");
        out.println("  2) Create a request            9) Requests waiting for me");
        out.println("  3) Submit a draft             10) Request details and history");
        out.println("  4) Approve                    11) All requests");
        out.println("  5) Reject                     12) Run end-of-day check now");
        out.println("  6) Cancel a request           13) Advance clock by N days");
        out.println("  7) Reopen an expired campaign  0) Exit");
    }

    private void handle(String choice) {
        switch (choice) {
            case "1" -> switchUser();
            case "2" -> createRequest();
            case "3" -> submitDraft();
            case "4" -> approve();
            case "5" -> reject();
            case "6" -> cancel();
            case "7" -> reopenCampaign();
            case "8" -> printer.table(service.requestsOf(user));
            case "9" -> printer.table(service.pendingFor(user));
            case "10" -> printer.details(service.find(askLong("Request id")));
            case "11" -> printer.table(service.allRequests());
            case "12" -> endOfDay();
            case "13" -> advanceClock();
            default -> out.println("  Unknown option");
        }
    }

    // ------------------------------------------------------------------

    private void switchUser() {
        List<Person> people = service.organization().people();
        for (int i = 0; i < people.size(); i++) {
            out.printf("  %2d) %s%n", i + 1, people.get(i));
        }
        int index = askInt("Who are you") - 1;
        if (index < 0 || index >= people.size()) {
            throw new IllegalArgumentException("No such person");
        }
        user = people.get(index);
    }

    private void createRequest() {
        if (!user.is(Role.CAFE_MANAGER)) {
            out.println("  Only cafe managers open requests. Switch user first (option 1).");
            return;
        }
        RequestType[] types = RequestType.values();
        for (int i = 0; i < types.length; i++) {
            out.printf("  %d) %s%n", i + 1, types[i].label());
        }
        int index = askInt("Type") - 1;
        if (index < 0 || index >= types.length) {
            throw new IllegalArgumentException("No such type");
        }
        Request created = switch (types[index]) {
            case FOOD -> service.createFoodRequest(user, ask("Item"), askInt("Quantity"), ask("Unit (kg, pcs...)"),
                    askMoney("Total amount (TL)"));
            case TABLEWARE -> service.createTablewareRequest(user, ask("Item"), askInt("Quantity (pieces)"),
                    askMoney("Total amount (TL)"));
            case MAINTENANCE -> service.createMaintenanceRequest(user, ask("Equipment"), ask("Issue"),
                    askMoney("Estimated cost (TL)"));
            case HIRING -> service.createHiringRequest(user, ask("Candidate name"),
                    ask("Position (barista, cashier, cook, shift supervisor)"), askInt("Years of experience"),
                    askMoney("Agreed monthly salary (TL)"), ask("Special reason (optional)"));
            case LEAVE -> service.createLeaveRequest(user, ask("Employee name"), askDate("Start date"),
                    askDate("End date"), ask("Reason"));
            case MENU_ITEM -> service.createMenuItemRequest(user, ask("Product name"), askMoney("Price (TL)"),
                    ask("Description"));
            case CAMPAIGN -> service.createCampaignRequest(user, ask("Campaign name (combos are campaigns too)"),
                    ask("Description"), askDate("Start date"), askDate("End date"), askInt("Discount %"));
            case SPECIAL -> {
                out.println("  You have " + service.remainingSpecialRequests(user) + " special request(s) left this month.");
                yield service.createSpecialRequest(user, ask("Title"), ask("Why is it special?"),
                        askOptionalMoney("Estimated amount in TL (optional)"));
            }
        };
        out.println("  Draft #" + created.id() + " created.");
        if (askYesNo("Submit now?")) {
            service.submit(created.id(), user);
            printer.details(created);
        }
    }

    private void submitDraft() {
        Request r = service.submit(askLong("Draft id"), user);
        printer.details(r);
    }

    private void approve() {
        List<Request> pending = service.pendingFor(user);
        printer.table(pending);
        if (pending.isEmpty()) {
            return;
        }
        long id = askLong("Request id to approve");
        Request request = service.find(id);
        String note = ask("Note (optional)");
        if (request instanceof SpecialRequest special && !special.isRouted() && user.is(Role.REGIONAL_MANAGER)) {
            Department department = askDepartment();
            service.approveAndRoute(id, user, department, note);
        } else {
            service.approve(id, user, note);
        }
        printer.details(request);
    }

    private void reject() {
        List<Request> pending = service.pendingFor(user);
        printer.table(pending);
        if (pending.isEmpty()) {
            return;
        }
        Request r = service.reject(askLong("Request id to reject"), user, ask("Reason"));
        printer.details(r);
    }

    private void cancel() {
        Request r = service.cancel(askLong("Request id to cancel"), user);
        printer.details(r);
    }

    private void reopenCampaign() {
        long id = askLong("Expired campaign id");
        LocalDate start = askDate("New start date");
        LocalDate end = askDate("New end date");
        String discount = ask("New discount % (empty = keep)");
        Integer percent = discount.isEmpty() ? null : Integer.valueOf(discount);
        boolean submitNow = askYesNo("Submit again now?");
        printer.details(service.renewCampaign(id, user, start, end, percent, submitNow));
    }

    private void endOfDay() {
        List<Request> expired = service.runEndOfDayCheck();
        out.println("  End-of-day check for " + service.today() + ": " + expired.size() + " campaign(s) expired.");
    }

    private void advanceClock() {
        int days = askInt("Days");
        List<Request> expired = service.advanceDays(days);
        out.println("  Today is now " + service.today() + ". " + expired.size() + " campaign(s) expired on the way.");
    }

    // ------------------------------------------------------------------
    // Input helpers
    // ------------------------------------------------------------------

    private String ask(String prompt) {
        out.print("  " + prompt + ": ");
        out.flush();
        if (!in.hasNextLine()) {
            throw new EndOfInput();
        }
        return in.nextLine().trim();
    }

    private int askInt(String prompt) {
        return Integer.parseInt(ask(prompt));
    }

    private long askLong(String prompt) {
        return Long.parseLong(ask(prompt).replace("#", ""));
    }

    private BigDecimal askMoney(String prompt) {
        return Money.parse(ask(prompt));
    }

    private BigDecimal askOptionalMoney(String prompt) {
        String value = ask(prompt);
        return value.isEmpty() ? null : Money.parse(value);
    }

    /** yyyy-MM-dd, "today" or "+N" (N days from today). */
    private LocalDate askDate(String prompt) {
        String value = ask(prompt + " (yyyy-mm-dd, today, +N)");
        if (value.isEmpty() || value.equalsIgnoreCase("today")) {
            return service.today();
        }
        if (value.startsWith("+")) {
            return service.today().plusDays(Long.parseLong(value.substring(1)));
        }
        return LocalDate.parse(value);
    }

    private boolean askYesNo(String prompt) {
        return ask(prompt + " (y/n)").toLowerCase().startsWith("y");
    }

    private Department askDepartment() {
        Department[] departments = Department.values();
        out.println("  Which HQ department should handle this special request?");
        for (int i = 0; i < departments.length; i++) {
            out.printf("  %d) %s%n", i + 1, departments[i].label());
        }
        int index = askInt("Department") - 1;
        if (index < 0 || index >= departments.length) {
            throw new IllegalArgumentException("No such department");
        }
        return departments[index];
    }

    /** Signals that standard input was closed. */
    private static final class EndOfInput extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
