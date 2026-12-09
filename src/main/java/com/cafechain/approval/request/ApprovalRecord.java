package com.cafechain.approval.request;

import com.cafechain.approval.domain.Person;

import java.time.LocalDate;

/**
 * One approved step of a request, with the approver's note. The notes travel with the request,
 * so every later approver can read what the earlier ones wrote.
 */
public record ApprovalRecord(LocalDate date, Person approver, String step, String note) {

    public boolean hasNote() {
        return note != null && !note.isBlank();
    }

    @Override
    public String toString() {
        return date + "  " + step + " - " + approver.name() + ": " + (hasNote() ? "\"" + note + "\"" : "(no note)");
    }
}
