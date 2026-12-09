package com.cafechain.approval.rules;

import com.cafechain.approval.request.CampaignRequest;
import com.cafechain.approval.request.Request;

/** A campaign must end after it starts and must not have ended already. */
public final class CampaignDateRule extends RuleHandler {

    @Override
    protected RuleResult evaluate(Request request) {
        if (!(request instanceof CampaignRequest campaign)) {
            return RuleResult.pass();
        }
        if (!campaign.endDate().isAfter(campaign.startDate())) {
            return RuleResult.reject(name(), "end date " + campaign.endDate()
                    + " must be after start date " + campaign.startDate());
        }
        if (campaign.endDate().isBefore(campaign.today())) {
            return RuleResult.reject(name(), "end date " + campaign.endDate() + " is already in the past");
        }
        return RuleResult.pass();
    }
}
