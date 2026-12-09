package com.cafechain.approval.domain;

import java.util.Objects;

/** A branch of the cafe chain. */
public record Cafe(String id, String name, String region) {

    public Cafe {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(region, "region");
    }

    @Override
    public String toString() {
        return name + " (" + region + ")";
    }
}
