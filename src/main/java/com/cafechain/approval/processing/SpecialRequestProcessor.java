package com.cafechain.approval.processing;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Level;
import com.cafechain.approval.quota.SpecialRequestQuota;
import com.cafechain.approval.request.SpecialRequest;

/**
 * Template Method - concrete class for special requests: checks the monthly quota before submitting,
 * skips the rule chain and is always LARGE.
 */
public final class SpecialRequestProcessor extends RequestProcessor<SpecialRequest> {

    private final SpecialRequestQuota quota;

    public SpecialRequestProcessor(PolicyConfig config, SpecialRequestQuota quota) {
        super(SpecialRequest.class, config);
        this.quota = quota;
    }

    @Override
    protected void validate(SpecialRequest request) {
        require(hasText(request.title()), "Title is required");
        require(hasText(request.description()), "Explain why this request is special");
        request.amount().ifPresent(a -> require(a.signum() > 0, "Estimated amount must be positive"));
    }

    @Override
    protected void beforeSubmit(SpecialRequest request) {
        quota.check(request.requester(), request.today());
    }

    @Override
    protected Level initialLevel(SpecialRequest request) {
        return Level.LARGE;
    }

    @Override
    protected boolean usesRuleChain() {
        return false;
    }
}
