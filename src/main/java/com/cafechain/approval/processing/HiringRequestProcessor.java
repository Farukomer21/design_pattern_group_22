package com.cafechain.approval.processing;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Level;
import com.cafechain.approval.reference.SalaryReference;
import com.cafechain.approval.request.HiringRequest;
import com.cafechain.approval.rules.RuleHandler;
import com.cafechain.approval.rules.SalaryRule;

import java.util.List;

/** Template Method - concrete class for hiring. Starts at MEDIUM; the salary rule may reject it or raise it. */
public final class HiringRequestProcessor extends RequestProcessor<HiringRequest> {

    private final SalaryReference salaries;

    public HiringRequestProcessor(PolicyConfig config, SalaryReference salaries) {
        super(HiringRequest.class, config);
        this.salaries = salaries;
    }

    @Override
    protected void validate(HiringRequest request) {
        require(hasText(request.candidateName()), "Candidate name is required");
        require(hasText(request.position()), "Position is required");
        require(request.yearsOfExperience() >= 0, "Years of experience cannot be negative");
        require(request.offeredSalary() != null && request.offeredSalary().signum() > 0,
                "Offered salary must be positive");
        salaries.getSalary(request.position(), request.yearsOfExperience()); // unknown position -> ValidationException
    }

    @Override
    protected Level initialLevel(HiringRequest request) {
        return Level.MEDIUM;
    }

    @Override
    protected List<RuleHandler> rules(HiringRequest request) {
        return List.of(new SalaryRule(salaries, config));
    }

    @Override
    protected void onApproved(HiringRequest request) {
        request.note(request.candidateName() + " can be added to the staff of " + request.requester().cafe().name());
    }
}
