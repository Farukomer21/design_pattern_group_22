package com.cafechain.approval.request;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Money;
import com.cafechain.approval.domain.Person;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;

/** Repair or overhaul of a piece of equipment. */
public final class MaintenanceRequest extends Request {

    private final String equipment;
    private final String issue;
    private final BigDecimal estimatedCost;

    public MaintenanceRequest(long id, Person requester, Clock clock,
                              String equipment, String issue, BigDecimal estimatedCost) {
        super(id, RequestType.MAINTENANCE, requester, clock);
        this.equipment = equipment;
        this.issue = issue;
        this.estimatedCost = estimatedCost;
    }

    public String equipment() {
        return equipment;
    }

    public String issue() {
        return issue;
    }

    @Override
    public Optional<BigDecimal> amount() {
        return Optional.ofNullable(estimatedCost);
    }

    @Override
    public Department department() {
        return Department.MAINTENANCE;
    }

    @Override
    public String summary() {
        return equipment + ": " + issue + ", " + Money.format(estimatedCost);
    }
}
