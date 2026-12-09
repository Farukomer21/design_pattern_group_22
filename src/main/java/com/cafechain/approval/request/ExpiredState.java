package com.cafechain.approval.request;

import com.cafechain.approval.domain.Person;

/** A campaign whose end date has passed. The requester can reopen it as a draft, edit it and send it again. */
public final class ExpiredState extends AbstractRequestState {

    @Override
    public RequestStatus status() {
        return RequestStatus.EXPIRED;
    }

    @Override
    public void reopen(Request request, Person actor) {
        requireRequester(request, actor);
        request.resetForResubmission();
        request.changeState(new DraftState(), actor, "Reopened as draft for editing");
    }
}
