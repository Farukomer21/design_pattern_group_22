package com.cafechain.approval.processing;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Level;
import com.cafechain.approval.request.LeaveRequest;

/** Template Method - concrete class for leave. No rule chain: goes straight to a human. Level from the number of days. */
public final class LeaveRequestProcessor extends RequestProcessor<LeaveRequest> {

    public LeaveRequestProcessor(PolicyConfig config) {
        super(LeaveRequest.class, config);
    }

    @Override
    protected void validate(LeaveRequest request) {
        require(hasText(request.employeeName()), "Employee name is required");
        require(request.startDate() != null && request.endDate() != null, "Start and end dates are required");
        require(!request.endDate().isBefore(request.startDate()), "End date cannot be before start date");
        require(!request.startDate().isBefore(request.today()), "Leave cannot start in the past");
    }

    @Override
    protected Level initialLevel(LeaveRequest request) {
        return config.levelForLeaveDays(request.days());
    }

    @Override
    protected boolean usesRuleChain() {
        return false;
    }

    @Override
    protected void onApproved(LeaveRequest request) {
        request.note(request.employeeName() + " is on leave " + request.startDate() + " to " + request.endDate());
    }
}
