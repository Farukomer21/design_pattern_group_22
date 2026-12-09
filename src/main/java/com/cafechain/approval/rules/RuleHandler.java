package com.cafechain.approval.rules;

import com.cafechain.approval.request.Request;

import java.util.List;

/**
 * Chain of Responsibility - Handler of the automatic rejection chain.
 *
 * <p>Each rule checks one thing. If the request breaks it, the chain stops and that rule's
 * message is returned. Otherwise the request is passed to the next rule. A rule may also raise
 * the request's approval level and let it continue (up to the LARGE ceiling).
 */
public abstract class RuleHandler {

    private RuleHandler next;

    /** Links the next rule and returns it, so chains can be written fluently. */
    public RuleHandler setNext(RuleHandler next) {
        this.next = next;
        return next;
    }

    /** Runs this rule and, if the request passes, the rest of the chain. */
    public final RuleResult check(Request request) {
        RuleResult result = evaluate(request);
        if (result.isRejection()) {
            return result;
        }
        if (result.raisesLevel()) {
            request.raiseLevel(name() + ": " + result.message());
        }
        return next == null ? RuleResult.pass() : next.check(request);
    }

    /** The check of this single rule. */
    protected abstract RuleResult evaluate(Request request);

    /** Rule name used in rejection messages and logs. */
    public String name() {
        return getClass().getSimpleName();
    }

    /** Links the given rules in order and returns the first one. */
    public static RuleHandler chainOf(List<RuleHandler> rules) {
        if (rules.isEmpty()) {
            throw new IllegalArgumentException("A rule chain needs at least one rule");
        }
        for (int i = 0; i < rules.size() - 1; i++) {
            rules.get(i).setNext(rules.get(i + 1));
        }
        return rules.get(0);
    }
}
