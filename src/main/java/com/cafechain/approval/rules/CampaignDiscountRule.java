package com.cafechain.approval.rules;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.request.CampaignRequest;
import com.cafechain.approval.request.Request;

/** A local campaign cannot give more than 40% discount. */
public final class CampaignDiscountRule extends RuleHandler {

    private final PolicyConfig config;

    public CampaignDiscountRule(PolicyConfig config) {
        this.config = config;
    }

    @Override
    protected RuleResult evaluate(Request request) {
        if (request instanceof CampaignRequest campaign
                && campaign.discountPercent() > config.campaignMaxDiscountPercent()) {
            return RuleResult.reject(name(), campaign.discountPercent() + "% discount is above the maximum of "
                    + config.campaignMaxDiscountPercent() + "%");
        }
        return RuleResult.pass();
    }
}
