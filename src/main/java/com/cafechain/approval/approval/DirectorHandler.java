package com.cafechain.approval.approval;

import com.cafechain.approval.domain.Level;
import com.cafechain.approval.domain.Organization;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.request.Request;

import java.util.Objects;

/** Second HQ check, done by the operations director, for LARGE requests only. */
public final class DirectorHandler extends ApprovalHandler {

    private final Organization organization;

    public DirectorHandler(Organization organization) {
        this.organization = Objects.requireNonNull(organization);
    }

    @Override
    protected boolean shouldReview(Request request) {
        return request.level() == Level.LARGE;
    }

    @Override
    public Person approverFor(Request request) {
        return organization.director();
    }

    @Override
    public String stepName() {
        return "HQ operations director";
    }
}
