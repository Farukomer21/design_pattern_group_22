package com.cafechain.approval.request;

import com.cafechain.approval.approval.ApprovalDecision;
import com.cafechain.approval.approval.ApprovalHandler;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.exception.IllegalTransitionException;
import com.cafechain.approval.exception.NotAuthorizedException;

/**
 * Default behaviour of every state: the operation is not allowed.
 * Concrete states override only the transitions that are valid for them.
 */
public abstract class AbstractRequestState implements RequestState {

    @Override
    public void submit(Request request, Person actor) {
        throw illegal(request, "submit");
    }

    @Override
    public void autoReject(Request request, String ruleName, String message) {
        throw illegal(request, "auto-reject");
    }

    @Override
    public void startReview(Request request, ApprovalHandler approvalChain) {
        throw illegal(request, "start the review of");
    }

    @Override
    public void approve(Request request, Person approver, ApprovalDecision decision) {
        throw illegal(request, "approve");
    }

    @Override
    public void reject(Request request, Person approver, String reason) {
        throw illegal(request, "reject");
    }

    @Override
    public void cancel(Request request, Person actor) {
        throw illegal(request, "cancel");
    }

    @Override
    public void expire(Request request) {
        throw illegal(request, "expire");
    }

    @Override
    public void reopen(Request request, Person actor) {
        throw illegal(request, "reopen");
    }

    protected IllegalTransitionException illegal(Request request, String action) {
        return new IllegalTransitionException("Cannot " + action + " request #" + request.id()
                + " while it is " + status());
    }

    protected static void requireRequester(Request request, Person actor) {
        if (!request.requester().equals(actor)) {
            throw new NotAuthorizedException(actor.name() + " is not the requester of request #" + request.id());
        }
    }

    protected static void requireCurrentApprover(Request request, Person approver) {
        Person expected = request.currentApprover()
                .orElseThrow(() -> new IllegalTransitionException("Request #" + request.id()
                        + " is not waiting for any approver"));
        if (!expected.equals(approver)) {
            throw new NotAuthorizedException("Request #" + request.id() + " is waiting for "
                    + expected.name() + ", not " + approver.name());
        }
    }

    @Override
    public String toString() {
        return status().name();
    }
}
