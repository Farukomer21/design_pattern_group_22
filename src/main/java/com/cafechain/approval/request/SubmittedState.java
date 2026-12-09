package com.cafechain.approval.request;

import com.cafechain.approval.approval.ApprovalHandler;
import com.cafechain.approval.domain.Person;

/**
 * A request that has been sent and is being processed: its level is set and the rule chain runs.
 * From here it is either rejected automatically or enters review.
 */
public final class SubmittedState extends AbstractRequestState {

    @Override
    public RequestStatus status() {
        return RequestStatus.SUBMITTED;
    }

    @Override
    public void autoReject(Request request, String ruleName, String message) {
        request.setClosingReason(ruleName + ": " + message);
        request.changeState(new RejectedState(), null, "Automatically rejected by " + ruleName + ": " + message);
    }

    @Override
    public void startReview(Request request, ApprovalHandler approvalChain) {
        // Chain of Responsibility: the chain decides which step takes the request first.
        ApprovalHandler firstStep = approvalChain.handle(request);
        if (firstStep == null) {
            request.changeState(new ApprovedState(), null, "No approval step required");
            return;
        }
        request.changeState(new InReviewState(), null, "Entered review at level " + request.level());
        request.assign(firstStep);
    }

    @Override
    public void cancel(Request request, Person actor) {
        requireRequester(request, actor);
        request.changeState(new CancelledState(), actor, "Cancelled while being processed");
    }
}
