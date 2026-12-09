package com.cafechain.approval.request;

import com.cafechain.approval.approval.ApprovalDecision;
import com.cafechain.approval.approval.ApprovalHandler;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.exception.ValidationException;
import com.cafechain.approval.observer.EventType;

/**
 * A request waiting for human approvers. One state covers all levels; the request remembers which
 * approval step (handler of the approval chain) it is currently waiting for.
 */
public final class InReviewState extends AbstractRequestState {

    @Override
    public RequestStatus status() {
        return RequestStatus.IN_REVIEW;
    }

    @Override
    public void approve(Request request, Person approver, ApprovalDecision decision) {
        requireCurrentApprover(request, approver);
        ApprovalHandler step = request.currentStepHandler();

        // Hook of the current step (e.g. the regional manager routes a special request).
        step.onApproved(request, decision);
        request.recordApproval(approver, step.stepName(), decision.note());
        request.publish(EventType.STEP_APPROVED, approver, null, step.stepName() + " approved" + decision.noteSuffix());

        // Chain of Responsibility: pass the request on; the next step that must review it takes it.
        ApprovalHandler next = step.passToNext(request);
        if (next == null) {
            request.assign(null);
            request.changeState(new ApprovedState(), approver, "Final approval");
        } else {
            request.assign(next);
        }
    }

    @Override
    public void reject(Request request, Person approver, String reason) {
        requireCurrentApprover(request, approver);
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("A reason is required to reject request #" + request.id());
        }
        String stepName = request.currentStepHandler().stepName();
        request.assign(null);
        request.setClosingReason(reason);
        request.changeState(new RejectedState(), approver, "Rejected at " + stepName + ": " + reason);
    }

    @Override
    public void cancel(Request request, Person actor) {
        requireRequester(request, actor);
        request.assign(null);
        request.changeState(new CancelledState(), actor, "Cancelled during review");
    }
}
