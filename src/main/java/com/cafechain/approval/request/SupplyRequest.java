package com.cafechain.approval.request;

import com.cafechain.approval.domain.Money;
import com.cafechain.approval.domain.Person;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;

/** Common fields of item purchases (food, tableware): an item, a quantity and a total amount. */
public abstract class SupplyRequest extends Request {

    private final String itemName;
    private final int quantity;
    private final String unit;
    private final BigDecimal totalAmount;

    protected SupplyRequest(long id, RequestType type, Person requester, Clock clock,
                            String itemName, int quantity, String unit, BigDecimal totalAmount) {
        super(id, type, requester, clock);
        this.itemName = itemName;
        this.quantity = quantity;
        this.unit = unit;
        this.totalAmount = totalAmount;
    }

    public String itemName() {
        return itemName;
    }

    public int quantity() {
        return quantity;
    }

    public String unit() {
        return unit;
    }

    @Override
    public Optional<BigDecimal> amount() {
        return Optional.ofNullable(totalAmount);
    }

    @Override
    public String summary() {
        return quantity + " " + unit + " " + itemName + ", " + Money.format(totalAmount);
    }
}
