package com.cafechain.approval.request;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Money;
import com.cafechain.approval.domain.Person;

import java.math.BigDecimal;
import java.time.Clock;

/** Adds a local product to the cafe's menu. */
public final class MenuItemRequest extends Request {

    private final String productName;
    private final BigDecimal price;
    private final String description;

    public MenuItemRequest(long id, Person requester, Clock clock,
                           String productName, BigDecimal price, String description) {
        super(id, RequestType.MENU_ITEM, requester, clock);
        this.productName = productName;
        this.price = price;
        this.description = description;
    }

    public String productName() {
        return productName;
    }

    public BigDecimal price() {
        return price;
    }

    public String description() {
        return description;
    }

    @Override
    public Department department() {
        return Department.MARKETING;
    }

    @Override
    public String summary() {
        return "Add '" + productName + "' at " + Money.format(price);
    }
}
