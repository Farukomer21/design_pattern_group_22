package com.cafechain.approval.request;

/** Final state: rejected by a rule or by an approver. A new request has to be opened instead. */
public final class RejectedState extends AbstractRequestState {

    @Override
    public RequestStatus status() {
        return RequestStatus.REJECTED;
    }
}
