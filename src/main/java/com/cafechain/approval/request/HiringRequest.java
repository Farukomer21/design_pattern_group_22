package com.cafechain.approval.request;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Money;
import com.cafechain.approval.domain.Person;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;

/** Request to hire a new employee for the cafe at an agreed salary. */
public final class HiringRequest extends Request {

    private final String candidateName;
    private final String position;
    private final int yearsOfExperience;
    private final BigDecimal offeredSalary;
    private final String justification;

    public HiringRequest(long id, Person requester, Clock clock, String candidateName, String position,
                         int yearsOfExperience, BigDecimal offeredSalary, String justification) {
        super(id, RequestType.HIRING, requester, clock);
        this.candidateName = candidateName;
        this.position = position;
        this.yearsOfExperience = yearsOfExperience;
        this.offeredSalary = offeredSalary;
        this.justification = justification;
    }

    public String candidateName() {
        return candidateName;
    }

    public String position() {
        return position;
    }

    public int yearsOfExperience() {
        return yearsOfExperience;
    }

    public BigDecimal offeredSalary() {
        return offeredSalary;
    }

    /** Optional special reason for the hire (e.g. why the salary is high). */
    public Optional<String> justification() {
        return Optional.ofNullable(justification).filter(s -> !s.isBlank());
    }

    @Override
    public Department department() {
        return Department.HUMAN_RESOURCES;
    }

    @Override
    public String summary() {
        return candidateName + " as " + position + " (" + yearsOfExperience + " yrs), "
                + Money.format(offeredSalary) + "/month";
    }
}
