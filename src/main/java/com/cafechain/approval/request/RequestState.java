package com.cafechain.approval.request;

import com.cafechain.approval.approval.ApprovalDecision;
import com.cafechain.approval.approval.ApprovalHandler;
import com.cafechain.approval.domain.Person;

/**
 * State pattern - State interface.
 *
 * <p>Every lifecycle operation of a {@link Request} is declared here. Each concrete state implements
 * only the operations that are valid in it; the others are rejected by {@link AbstractRequestState}
 * with an {@link com.cafechain.approval.exception.IllegalTransitionException}.
 */
public interface RequestState {

    RequestStatus status();

    /** Only drafts can be edited. */
    default boolean isEditable() {
        return false;
    }

    void submit(Request request, Person actor);

    void autoReject(Request request, String ruleName, String message);

    void startReview(Request request, ApprovalHandler approvalChain);

    void approve(Request request, Person approver, ApprovalDecision decision);

    void reject(Request request, Person approver, String reason);

    void cancel(Request request, Person actor);

    void expire(Request request);

    void reopen(Request request, Person actor);
}
