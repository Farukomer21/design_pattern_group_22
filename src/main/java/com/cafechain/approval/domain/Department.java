package com.cafechain.approval.domain;

/** HQ departments. Each one has a category manager who reviews MEDIUM and LARGE requests of its area. */
public enum Department {
    FOOD("Food"),
    TABLEWARE("Tableware"),
    MAINTENANCE("Maintenance"),
    HUMAN_RESOURCES("Human Resources"),
    MARKETING("Marketing");

    private final String label;

    Department(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
