package com.cafechain.approval.request;

/** Final state: withdrawn by the requester before a decision. */
public final class CancelledState extends AbstractRequestState {

    @Override
    public RequestStatus status() {
        return RequestStatus.CANCELLED;
    }
}
