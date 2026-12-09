package com.cafechain.approval.rules;

/**
 * Outcome of one rule.
 *
 * @param outcome PASS, REJECT or RAISE_LEVEL
 * @param rule    name of the rule that produced it
 * @param message explanation (the rejection message shown to the requester)
 */
public record RuleResult(Outcome outcome, String rule, String message) {

    public enum Outcome {
        /** The request satisfies the rule. */
        PASS,
        /** The request breaks the rule; the chain stops here. */
        REJECT,
        /** The request may continue but needs one more approval level. */
        RAISE_LEVEL
    }

    public static RuleResult pass() {
        return new RuleResult(Outcome.PASS, null, null);
    }

    public static RuleResult reject(String rule, String message) {
        return new RuleResult(Outcome.REJECT, rule, message);
    }

    public static RuleResult raiseLevel(String rule, String message) {
        return new RuleResult(Outcome.RAISE_LEVEL, rule, message);
    }

    public boolean isRejection() {
        return outcome == Outcome.REJECT;
    }

    public boolean raisesLevel() {
        return outcome == Outcome.RAISE_LEVEL;
    }
}
