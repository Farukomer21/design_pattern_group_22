package com.cafechain.approval.processing;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.request.FoodRequest;
import com.cafechain.approval.rules.FoodQuantityRule;
import com.cafechain.approval.rules.RuleHandler;

import java.util.List;

/** Template Method - concrete class for food supplies. */
public final class FoodRequestProcessor extends AmountBasedProcessor<FoodRequest> {

    public FoodRequestProcessor(PolicyConfig config) {
        super(FoodRequest.class, config);
    }

    @Override
    protected void validateDetails(FoodRequest request) {
        require(hasText(request.itemName()), "Item name is required");
        require(request.quantity() > 0, "Quantity must be positive");
        require(hasText(request.unit()), "Unit is required (kg, pcs, ...)");
    }

    @Override
    protected List<RuleHandler> specificRules(FoodRequest request) {
        return List.of(new FoodQuantityRule(config));
    }
}
