package com.cafechain.approval.processing;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Level;
import com.cafechain.approval.exception.ValidationException;
import com.cafechain.approval.request.CampaignRequest;
import com.cafechain.approval.rules.CampaignDateRule;
import com.cafechain.approval.rules.CampaignDiscountRule;
import com.cafechain.approval.rules.RuleHandler;
import com.cafechain.approval.rules.RuleResult;

import java.util.List;

/** Template Method - concrete class for campaigns (combos included). Level from the discount. */
public final class CampaignRequestProcessor extends RequestProcessor<CampaignRequest> {

    public CampaignRequestProcessor(PolicyConfig config) {
        super(CampaignRequest.class, config);
    }

    @Override
    protected void validate(CampaignRequest request) {
        require(hasText(request.campaignName()), "Campaign name is required");
        require(request.startDate() != null && request.endDate() != null,
                "Start and end dates are required (use a far end date for a permanent campaign)");
        require(request.discountPercent() > 0 && request.discountPercent() < 100,
                "Discount must be between 1 and 99 percent");
    }

    /** Check proposed renewal values before the original campaign leaves its expired state. */
    public void validateRenewal(CampaignRequest proposal) {
        validate(proposal);
        RuleResult result = RuleHandler.chainOf(rules(proposal)).check(proposal);
        if (result.isRejection()) {
            throw new ValidationException(result.message());
        }
    }

    @Override
    protected Level initialLevel(CampaignRequest request) {
        return config.levelForDiscount(request.discountPercent());
    }

    @Override
    protected List<RuleHandler> rules(CampaignRequest request) {
        return List.of(new CampaignDateRule(), new CampaignDiscountRule(config));
    }

    @Override
    protected void onApproved(CampaignRequest request) {
        request.note("Campaign is active from " + request.startDate() + " to " + request.endDate());
    }
}
