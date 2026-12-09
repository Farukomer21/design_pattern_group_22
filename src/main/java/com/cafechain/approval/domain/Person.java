package com.cafechain.approval.domain;

import java.util.Objects;

/**
 * Someone who takes part in the workflow. Which optional fields are filled depends on the role:
 * cafe managers have a cafe (and its region), regional managers a region, category managers a department.
 */
public record Person(String id, String name, Role role, Cafe cafe, String region, Department department) {

    public Person {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(role, "role");
    }

    public static Person cafeManager(String id, String name, Cafe cafe) {
        return new Person(id, name, Role.CAFE_MANAGER, Objects.requireNonNull(cafe), cafe.region(), null);
    }

    public static Person regionalManager(String id, String name, String region) {
        return new Person(id, name, Role.REGIONAL_MANAGER, null, Objects.requireNonNull(region), null);
    }

    public static Person categoryManager(String id, String name, Department department) {
        return new Person(id, name, Role.CATEGORY_MANAGER, null, null, Objects.requireNonNull(department));
    }

    public static Person director(String id, String name) {
        return new Person(id, name, Role.DIRECTOR, null, null, null);
    }

    public boolean is(Role other) {
        return role == other;
    }

    /** Short description of the person's position, e.g. "Cafe manager, Lara". */
    public String describe() {
        return switch (role) {
            case CAFE_MANAGER -> "Cafe manager, " + cafe.name();
            case REGIONAL_MANAGER -> "Regional manager, " + region;
            case CATEGORY_MANAGER -> "HQ " + department.label() + " manager";
            case DIRECTOR -> "HQ operations director";
        };
    }

    @Override
    public String toString() {
        return name + " (" + describe() + ")";
    }
}
