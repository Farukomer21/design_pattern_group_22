package com.cafechain.approval.rules;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.request.FoodRequest;
import com.cafechain.approval.request.Request;

/** One food item cannot be requested in more than 50 kg / pieces at once. */
public final class FoodQuantityRule extends RuleHandler {

    private final PolicyConfig config;

    public FoodQuantityRule(PolicyConfig config) {
        this.config = config;
    }

    @Override
    protected RuleResult evaluate(Request request) {
        if (request instanceof FoodRequest food && food.quantity() > config.foodMaxQuantityPerItem()) {
            return RuleResult.reject(name(), food.quantity() + " " + food.unit() + " of " + food.itemName()
                    + " is more than the maximum of " + config.foodMaxQuantityPerItem() + " per item");
        }
        return RuleResult.pass();
    }
}
