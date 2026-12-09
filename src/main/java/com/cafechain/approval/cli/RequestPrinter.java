package com.cafechain.approval.cli;

import com.cafechain.approval.domain.Person;
import com.cafechain.approval.request.ApprovalRecord;
import com.cafechain.approval.request.CampaignRequest;
import com.cafechain.approval.request.HiringRequest;
import com.cafechain.approval.request.LeaveRequest;
import com.cafechain.approval.request.MenuItemRequest;
import com.cafechain.approval.request.SpecialRequest;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.StatusChange;

import java.io.PrintStream;
import java.util.List;

/** Console formatting of requests: a table and a detailed view with the status history. */
public final class RequestPrinter {

    private final PrintStream out;

    public RequestPrinter(PrintStream out) {
        this.out = out;
    }

    public void table(List<Request> requests) {
        if (requests.isEmpty()) {
            out.println("  (no requests)");
            return;
        }
        out.printf("  %-4s %-11s %-10s %-7s %-14s %-14s %s%n",
                "ID", "TYPE", "STATUS", "LEVEL", "REQUESTER", "WAITING FOR", "SUMMARY");
        for (Request r : requests) {
            out.printf("  %-4s %-11s %-10s %-7s %-14s %-14s %s%n",
                    "#" + r.id(),
                    r.type().label(),
                    r.status(),
                    r.level() == null ? "-" : r.level(),
                    r.requester().name(),
                    r.currentApprover().map(Person::name).orElse("-"),
                    r.summary());
        }
    }

    private void printDescription(String label, String text) {
        if (text != null && !text.isBlank()) {
            out.printf("    %-12s: %s%n", label, text);
        }
    }

    public void details(Request r) {
        out.println("  Request #" + r.id() + " - " + r.type().label());
        out.println("    Summary     : " + r.summary());
        if (r instanceof HiringRequest hiring) {
            hiring.justification().ifPresent(text -> out.println("    Justification: " + text));
        } else if (r instanceof LeaveRequest leave) {
            printDescription("Leave reason", leave.reason());
        } else if (r instanceof SpecialRequest special) {
            printDescription("Rationale", special.description());
        } else if (r instanceof CampaignRequest campaign) {
            printDescription("Description", campaign.description());
        } else if (r instanceof MenuItemRequest item) {
            printDescription("Description", item.description());
        }
        out.println("    Requester   : " + r.requester());
        out.println("    Status      : " + r.status());
        out.println("    Level       : " + (r.level() == null ? "- (set on submit)" : r.level()));
        if (!r.levelUpReasons().isEmpty()) {
            out.println("    Raised by   : " + String.join("; ", r.levelUpReasons()));
        }
        r.currentApprover().ifPresent(p -> out.println("    Waiting for : " + p + " [" + r.currentStepName().orElse("") + "]"));
        r.closingReason().ifPresent(reason -> out.println("    Reason      : " + reason));
        if (!r.approvals().isEmpty()) {
            out.println("    Approvals   :");
            for (ApprovalRecord record : r.approvals()) {
                out.println("      " + record.date() + "  " + record.approver().name() + " (" + record.step() + ")");
                out.println("        note: " + (record.hasNote() ? "\"" + record.note() + "\"" : "-"));
            }
        }
        out.println("    History     :");
        for (StatusChange change : r.history()) {
            out.println("      " + change);
        }
    }
}
