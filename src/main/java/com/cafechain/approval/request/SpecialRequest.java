package com.cafechain.approval.request;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Money;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.exception.IllegalTransitionException;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;

/**
 * A request that fits no other type (e.g. producing region-specific cups). It skips the rule chain,
 * is always LARGE and is limited by a monthly quota. The regional manager decides which HQ department
 * handles it when approving the first step.
 */
public final class SpecialRequest extends Request {

    private final String title;
    private final String description;
    private final BigDecimal estimatedAmount;
    private Department routedDepartment;

    public SpecialRequest(long id, Person requester, Clock clock,
                          String title, String description, BigDecimal estimatedAmount) {
        super(id, RequestType.SPECIAL, requester, clock);
        this.title = title;
        this.description = description;
        this.estimatedAmount = estimatedAmount;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public boolean isRouted() {
        return routedDepartment != null;
    }

    /** Set by the regional manager while approving the first step. */
    public void routeTo(Department department) {
        if (status() != RequestStatus.IN_REVIEW || isRouted()) {
            throw new IllegalTransitionException("Special request #" + id()
                    + " can only be routed once, during its first review step");
        }
        routedDepartment = department;
        note("Routed to HQ " + department.label());
    }

    @Override
    public Department department() {
        if (routedDepartment == null) {
            throw new IllegalStateException("Special request #" + id() + " has not been routed to an HQ department yet");
        }
        return routedDepartment;
    }

    @Override
    public Optional<BigDecimal> amount() {
        return Optional.ofNullable(estimatedAmount);
    }

    @Override
    public String summary() {
        String amountPart = estimatedAmount == null ? "" : ", est. " + Money.format(estimatedAmount);
        return title + amountPart;
    }
}
