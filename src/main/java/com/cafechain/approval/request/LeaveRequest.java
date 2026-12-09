package com.cafechain.approval.request;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Person;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Leave for a cafe employee, opened by the cafe manager on the employee's behalf. */
public final class LeaveRequest extends Request {

    private final String employeeName;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final String reason;

    public LeaveRequest(long id, Person requester, Clock clock,
                        String employeeName, LocalDate startDate, LocalDate endDate, String reason) {
        super(id, RequestType.LEAVE, requester, clock);
        this.employeeName = employeeName;
        this.startDate = startDate;
        this.endDate = endDate;
        this.reason = reason;
    }

    public String employeeName() {
        return employeeName;
    }

    public LocalDate startDate() {
        return startDate;
    }

    public LocalDate endDate() {
        return endDate;
    }

    public String reason() {
        return reason;
    }

    /** Number of leave days, both ends included. */
    public long days() {
        return ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    @Override
    public Department department() {
        return Department.HUMAN_RESOURCES;
    }

    @Override
    public String summary() {
        return employeeName + ", " + days() + " day(s) " + startDate + " to " + endDate;
    }
}
