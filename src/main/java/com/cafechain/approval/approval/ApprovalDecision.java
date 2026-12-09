package com.cafechain.approval.approval;

import com.cafechain.approval.domain.Department;

/**
 * What an approver submits together with an approval.
 *
 * @param note    optional comment
 * @param routeTo HQ department chosen by the regional manager for a special request (null otherwise)
 */
public record ApprovalDecision(String note, Department routeTo) {

    public static ApprovalDecision of(String note) {
        return new ApprovalDecision(note, null);
    }

    public static ApprovalDecision routingTo(Department department, String note) {
        return new ApprovalDecision(note, department);
    }

    /** " - note" when a note is present, empty otherwise (for log messages). */
    public String noteSuffix() {
        return note == null || note.isBlank() ? "" : " - \"" + note + "\"";
    }
}
