package com.cafechain.approval.request;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Person;

import java.math.BigDecimal;
import java.time.Clock;

/** Tableware such as cups, forks and plates. */
public final class TablewareRequest extends SupplyRequest {

    public TablewareRequest(long id, Person requester, Clock clock,
                            String itemName, int quantity, BigDecimal totalAmount) {
        super(id, RequestType.TABLEWARE, requester, clock, itemName, quantity, "pcs", totalAmount);
    }

    @Override
    public Department department() {
        return Department.TABLEWARE;
    }
}
