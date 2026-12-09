package com.cafechain.approval.request;

/** The kinds of request a cafe manager can open. */
public enum RequestType {
    FOOD("Food"),
    TABLEWARE("Tableware"),
    MAINTENANCE("Maintenance"),
    HIRING("Hiring"),
    LEAVE("Leave"),
    MENU_ITEM("Menu item"),
    CAMPAIGN("Campaign"),
    SPECIAL("Special");

    private final String label;

    RequestType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Only campaigns have an end date after which an approved request expires. */
    public boolean canExpire() {
        return this == CAMPAIGN;
    }
}
