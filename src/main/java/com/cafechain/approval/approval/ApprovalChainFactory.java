package com.cafechain.approval.approval;

import com.cafechain.approval.domain.Organization;

/** Builds the organisation's approval chain: regional manager -> HQ category manager -> HQ director. */
public final class ApprovalChainFactory {

    private ApprovalChainFactory() {
    }

    public static ApprovalHandler standardChain(Organization organization) {
        ApprovalHandler head = new RegionalManagerHandler(organization);
        head.setNext(new CategoryManagerHandler(organization))
                .setNext(new DirectorHandler(organization));
        return head;
    }
}
