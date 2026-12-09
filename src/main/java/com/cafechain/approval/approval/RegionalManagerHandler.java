package com.cafechain.approval.approval;

import com.cafechain.approval.domain.Organization;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.exception.ValidationException;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.SpecialRequest;

import java.util.Objects;

/**
 * First human step for every request: the regional manager of the requester's region.
 * For special requests the regional manager also chooses the HQ department that continues the review.
 */
public final class RegionalManagerHandler extends ApprovalHandler {

    private final Organization organization;

    public RegionalManagerHandler(Organization organization) {
        this.organization = Objects.requireNonNull(organization);
    }

    @Override
    protected boolean shouldReview(Request request) {
        return true;
    }

    @Override
    public Person approverFor(Request request) {
        return organization.regionalManagerOf(request.requester().region());
    }

    @Override
    public String stepName() {
        return "regional manager";
    }

    @Override
    public void onApproved(Request request, ApprovalDecision decision) {
        if (request instanceof SpecialRequest special && !special.isRouted()) {
            if (decision.routeTo() == null) {
                throw new ValidationException("Special request #" + request.id()
                        + ": the regional manager must choose the HQ department that handles it");
            }
            special.routeTo(decision.routeTo());
        }
    }
}
