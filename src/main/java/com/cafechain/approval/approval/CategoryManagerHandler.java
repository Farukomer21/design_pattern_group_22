package com.cafechain.approval.approval;

import com.cafechain.approval.domain.Level;
import com.cafechain.approval.domain.Organization;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.request.Request;

import java.util.Objects;

/** HQ manager of the request's department (food, tableware, HR, ...). Reviews MEDIUM and LARGE requests. */
public final class CategoryManagerHandler extends ApprovalHandler {

    private final Organization organization;

    public CategoryManagerHandler(Organization organization) {
        this.organization = Objects.requireNonNull(organization);
    }

    @Override
    protected boolean shouldReview(Request request) {
        return request.level().isAtLeast(Level.MEDIUM);
    }

    @Override
    public Person approverFor(Request request) {
        return organization.categoryManagerOf(request.department());
    }

    @Override
    public String stepName() {
        return "HQ category manager";
    }
}
