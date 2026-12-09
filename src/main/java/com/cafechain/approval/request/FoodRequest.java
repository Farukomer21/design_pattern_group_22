package com.cafechain.approval.request;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Person;

import java.math.BigDecimal;
import java.time.Clock;

/** Food supplies such as coffee beans, flour or chocolate. */
public final class FoodRequest extends SupplyRequest {

    public FoodRequest(long id, Person requester, Clock clock,
                       String itemName, int quantity, String unit, BigDecimal totalAmount) {
        super(id, RequestType.FOOD, requester, clock, itemName, quantity, unit, totalAmount);
    }

    @Override
    public Department department() {
        return Department.FOOD;
    }
}
