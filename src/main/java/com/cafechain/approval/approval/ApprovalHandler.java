package com.cafechain.approval.approval;

import com.cafechain.approval.domain.Person;
import com.cafechain.approval.request.Request;

/**
 * Chain of Responsibility - Handler of the human approval chain.
 *
 * <p>The chain is built once for the whole organisation:
 * regional manager -&gt; HQ category manager -&gt; HQ operations director.
 * Each handler decides by itself whether a request needs its review ({@link #shouldReview});
 * if not, it passes the request on. Because a human has to decide, the chain does not run in one
 * go: {@link #handle} returns the handler that took the request, the request waits there, and after
 * the approval {@link #passToNext} continues from that point.
 */
public abstract class ApprovalHandler {

    private ApprovalHandler next;

    /** Links the next handler and returns it, so chains can be written fluently. */
    public ApprovalHandler setNext(ApprovalHandler next) {
        this.next = next;
        return next;
    }

    /**
     * Either takes the request for review or passes it down the chain.
     *
     * @return the handler that will review the request, or null if no further review is needed
     */
    public final ApprovalHandler handle(Request request) {
        return shouldReview(request) ? this : passToNext(request);
    }

    /** Continues the chain after this handler approved. */
    public final ApprovalHandler passToNext(Request request) {
        return next == null ? null : next.handle(request);
    }

    /** Whether this step has to review the given request (usually depends on its level). */
    protected abstract boolean shouldReview(Request request);

    /** The person responsible for this step for the given request. */
    public abstract Person approverFor(Request request);

    /** Name of the step used in logs. */
    public abstract String stepName();

    /** Hook executed when this step approves, before passing the request on. Does nothing by default. */
    public void onApproved(Request request, ApprovalDecision decision) {
    }
}
