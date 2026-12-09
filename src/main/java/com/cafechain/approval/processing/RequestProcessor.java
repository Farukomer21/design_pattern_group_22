package com.cafechain.approval.processing;

import com.cafechain.approval.approval.ApprovalHandler;
import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Level;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.exception.IllegalTransitionException;
import com.cafechain.approval.exception.NotAuthorizedException;
import com.cafechain.approval.exception.ValidationException;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;
import com.cafechain.approval.rules.RuleHandler;
import com.cafechain.approval.rules.RuleResult;

import java.util.List;
import java.util.Objects;

/**
 * Template Method - Abstract class.
 *
 * <p>{@link #process} is the template method: every request type goes through the same fixed
 * sequence of steps, and subclasses only fill in the steps that differ for their type.
 *
 * <ol>
 *   <li>{@link #validate} - type specific field checks (abstract)</li>
 *   <li>{@link #beforeSubmit} - optional extra check, e.g. quota (hook)</li>
 *   <li>submit - Draft -&gt; Submitted (State pattern)</li>
 *   <li>{@link #initialLevel} - starting approval level (abstract)</li>
 *   <li>{@link #rules} - automatic rejection chain, skipped when {@link #usesRuleChain} is false
 *       (Chain of Responsibility)</li>
 *   <li>start review - the approval chain picks the first approver (Chain of Responsibility)</li>
 * </ol>
 * After the last approval, {@link #completeApproval} runs the {@link #onApproved} hook.
 *
 * @param <T> the request type this processor handles
 */
public abstract class RequestProcessor<T extends Request> {

    private final Class<T> type;
    protected final PolicyConfig config;

    protected RequestProcessor(Class<T> type, PolicyConfig config) {
        this.type = Objects.requireNonNull(type);
        this.config = Objects.requireNonNull(config);
    }

    /** The template method. Final, so the order of steps is the same for every request type. */
    public final void process(Request request, Person actor, ApprovalHandler approvalChain) {
        T typed = type.cast(request);
        if (typed.status() != RequestStatus.DRAFT) {
            throw new IllegalTransitionException("Only drafts can be submitted; request #" + typed.id()
                    + " is " + typed.status());
        }
        if (!typed.requester().equals(actor)) {
            throw new NotAuthorizedException(actor.name() + " is not the requester of request #" + typed.id());
        }

        validate(typed);
        beforeSubmit(typed);
        typed.submit(actor);
        typed.assignInitialLevel(initialLevel(typed));

        if (usesRuleChain()) {
            List<RuleHandler> rules = rules(typed);
            if (!rules.isEmpty()) {
                RuleResult result = RuleHandler.chainOf(rules).check(typed);
                if (result.isRejection()) {
                    typed.autoReject(result.rule(), result.message());
                    return;
                }
            }
        }
        typed.startReview(approvalChain);
    }

    /** Called once the request is fully approved. */
    public final void completeApproval(Request request) {
        onApproved(type.cast(request));
    }

    public boolean supports(Request request) {
        return type.isInstance(request);
    }

    // ---------------- steps every subclass must provide ----------------

    /** Checks the fields of the request. Throws {@link ValidationException}; the request stays a draft. */
    protected abstract void validate(T request);

    /** The level the request starts with, before any rule raises it. */
    protected abstract Level initialLevel(T request);

    // ---------------- hooks with a default behaviour ----------------

    /** Whether the automatic rejection chain runs for this type. Default: yes. */
    protected boolean usesRuleChain() {
        return true;
    }

    /** The rules of the automatic rejection chain, in order. A fresh list is built for each request. */
    protected List<RuleHandler> rules(T request) {
        return List.of();
    }

    /** Extra check right before submitting. Default: nothing. */
    protected void beforeSubmit(T request) {
    }

    /** Follow-up after the final approval. Default: nothing. */
    protected void onApproved(T request) {
    }

    // ---------------- helpers for subclasses ----------------

    protected static void require(boolean condition, String message) {
        if (!condition) {
            throw new ValidationException(message);
        }
    }

    protected static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
