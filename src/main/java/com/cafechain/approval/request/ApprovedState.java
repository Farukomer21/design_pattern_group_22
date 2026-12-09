package com.cafechain.approval.request;

/** Fully approved. Final for every type except campaigns, which expire after their end date. */
public final class ApprovedState extends AbstractRequestState {

    @Override
    public RequestStatus status() {
        return RequestStatus.APPROVED;
    }

    @Override
    public void expire(Request request) {
        if (!request.type().canExpire()) {
            throw illegal(request, "expire");
        }
        request.changeState(new ExpiredState(), null, "End date passed, campaign expired");
    }
}
