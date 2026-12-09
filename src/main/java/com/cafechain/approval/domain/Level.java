package com.cafechain.approval.domain;

/**
 * Approval level of a request. The declaration order matters: SMALL &lt; MEDIUM &lt; LARGE.
 *
 * <ul>
 *   <li>SMALL  - regional manager only</li>
 *   <li>MEDIUM - regional manager + HQ category manager</li>
 *   <li>LARGE  - regional manager + HQ category manager + HQ operations director</li>
 * </ul>
 */
public enum Level {
    SMALL, MEDIUM, LARGE;

    /** True when the level cannot be raised any further. */
    public boolean isMax() {
        return this == LARGE;
    }

    /** The next level up. LARGE is the ceiling and returns itself. */
    public Level next() {
        return isMax() ? this : values()[ordinal() + 1];
    }

    /** True when this level is the same as or higher than {@code other}. */
    public boolean isAtLeast(Level other) {
        return compareTo(other) >= 0;
    }
}
