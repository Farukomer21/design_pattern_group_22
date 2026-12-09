package com.cafechain.approval.processing;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Level;
import com.cafechain.approval.request.MenuItemRequest;

/** Template Method - concrete class for adding a local product to the menu. No rule chain, always MEDIUM. */
public final class MenuItemRequestProcessor extends RequestProcessor<MenuItemRequest> {

    public MenuItemRequestProcessor(PolicyConfig config) {
        super(MenuItemRequest.class, config);
    }

    @Override
    protected void validate(MenuItemRequest request) {
        require(hasText(request.productName()), "Product name is required");
        require(request.price() != null && request.price().signum() > 0, "Price must be positive");
    }

    @Override
    protected Level initialLevel(MenuItemRequest request) {
        return Level.MEDIUM;
    }

    @Override
    protected boolean usesRuleChain() {
        return false;
    }

    @Override
    protected void onApproved(MenuItemRequest request) {
        request.note("'" + request.productName() + "' can be added to the menu of " + request.requester().cafe().name());
    }
}
