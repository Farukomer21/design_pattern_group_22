package com.cafechain.approval.rules;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Money;
import com.cafechain.approval.request.Request;

import java.math.BigDecimal;
import java.util.Optional;

/** Food, tableware and maintenance requests may not exceed the hard limit (100,000 TL by default). */
public final class MaxAmountRule extends RuleHandler {

    private final PolicyConfig config;

    public MaxAmountRule(PolicyConfig config) {
        this.config = config;
    }

    @Override
    protected RuleResult evaluate(Request request) {
        Optional<BigDecimal> amount = request.amount();
        if (amount.isPresent() && amount.get().compareTo(config.hardAmountLimit()) > 0) {
            return RuleResult.reject(name(), "amount " + Money.format(amount.get())
                    + " is above the limit of " + Money.format(config.hardAmountLimit()));
        }
        return RuleResult.pass();
    }
}
