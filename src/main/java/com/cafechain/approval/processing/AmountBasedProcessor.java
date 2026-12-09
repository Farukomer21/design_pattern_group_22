package com.cafechain.approval.processing;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Level;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.rules.MaxAmountRule;
import com.cafechain.approval.rules.RuleHandler;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Intermediate template for purchases whose level comes from their amount (food, tableware, maintenance).
 * It fills in validate / initialLevel / rules and leaves only the type specific parts to subclasses.
 */
public abstract class AmountBasedProcessor<T extends Request> extends RequestProcessor<T> {

    protected AmountBasedProcessor(Class<T> type, PolicyConfig config) {
        super(type, config);
    }

    @Override
    protected final void validate(T request) {
        BigDecimal amount = request.amount().orElse(null);
        require(amount != null && amount.signum() > 0, "Amount must be a positive number");
        validateDetails(request);
    }

    @Override
    protected final Level initialLevel(T request) {
        return config.levelForAmount(request.amount().orElseThrow());
    }

    @Override
    protected final List<RuleHandler> rules(T request) {
        List<RuleHandler> rules = new ArrayList<>();
        rules.add(new MaxAmountRule(config));
        rules.addAll(specificRules(request));
        return rules;
    }

    /** Field checks of the concrete type. */
    protected abstract void validateDetails(T request);

    /** Rules that only apply to the concrete type, run after the common amount limit. */
    protected abstract List<RuleHandler> specificRules(T request);
}
