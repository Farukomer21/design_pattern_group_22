package com.cafechain.approval.request;

import com.cafechain.approval.domain.Person;

/** A request that is being prepared. It can be edited, submitted or cancelled. */
public final class DraftState extends AbstractRequestState {

    @Override
    public RequestStatus status() {
        return RequestStatus.DRAFT;
    }

    @Override
    public boolean isEditable() {
        return true;
    }

    @Override
    public void submit(Request request, Person actor) {
        requireRequester(request, actor);
        request.setSubmittedOn(request.today());
        request.changeState(new SubmittedState(), actor, "Submitted");
    }

    @Override
    public void cancel(Request request, Person actor) {
        requireRequester(request, actor);
        request.changeState(new CancelledState(), actor, "Draft cancelled");
    }
}
