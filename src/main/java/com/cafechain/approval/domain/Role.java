package com.cafechain.approval.domain;

/** Roles of the people taking part in the workflow. */
public enum Role {
    /** Opens requests for a cafe (also on behalf of its employees). */
    CAFE_MANAGER,
    /** First human approver of every request coming from the region. */
    REGIONAL_MANAGER,
    /** HQ manager of one department; reviews MEDIUM and LARGE requests. */
    CATEGORY_MANAGER,
    /** HQ operations director; second HQ check for LARGE requests. */
    DIRECTOR
}
