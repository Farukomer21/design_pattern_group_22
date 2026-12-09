package com.cafechain.approval.rules;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Money;
import com.cafechain.approval.reference.SalaryReference;
import com.cafechain.approval.request.HiringRequest;
import com.cafechain.approval.request.Request;

import java.math.BigDecimal;

/**
 * Compares the offered salary with the company's reference salary for the position and experience.
 * More than 3x the reference is rejected; more than 1.5x raises the approval level by one.
 */
public final class SalaryRule extends RuleHandler {

    private final SalaryReference salaries;
    private final PolicyConfig config;

    public SalaryRule(SalaryReference salaries, PolicyConfig config) {
        this.salaries = salaries;
        this.config = config;
    }

    @Override
    protected RuleResult evaluate(Request request) {
        if (!(request instanceof HiringRequest hiring)) {
            return RuleResult.pass();
        }
        BigDecimal reference = salaries.getSalary(hiring.position(), hiring.yearsOfExperience());
        BigDecimal offer = hiring.offeredSalary();
        String comparison = Money.format(offer) + " offered for a " + hiring.position()
                + " with " + hiring.yearsOfExperience() + " yrs (reference " + Money.format(reference) + ")";
        if (offer.compareTo(reference.multiply(BigDecimal.valueOf(config.salaryRejectRatio()))) > 0) {
            return RuleResult.reject(name(), comparison + " exceeds " + config.salaryRejectRatio() + "x the reference");
        }
        if (offer.compareTo(reference.multiply(BigDecimal.valueOf(config.salaryRaiseRatio()))) > 0) {
            return RuleResult.raiseLevel(name(), comparison + " exceeds " + config.salaryRaiseRatio() + "x the reference");
        }
        return RuleResult.pass();
    }
}
