package com.cafechain.approval.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

/**
 * Application clock that can be moved forward, so the demo can show day-based behaviour
 * (campaign expiry, monthly limits) without changing the computer's clock.
 */
public final class MutableClock extends Clock {

    private Instant instant;
    private final ZoneId zone;

    public MutableClock(Instant start, ZoneId zone) {
        this.instant = Objects.requireNonNull(start);
        this.zone = Objects.requireNonNull(zone);
    }

    /** Starts at the current real time. */
    public static MutableClock startingNow() {
        return new MutableClock(Instant.now(), ZoneId.systemDefault());
    }

    /** Starts at noon of the given date (handy for tests). */
    public static MutableClock startingAt(LocalDate date) {
        ZoneId zone = ZoneId.systemDefault();
        return new MutableClock(date.atTime(12, 0).atZone(zone).toInstant(), zone);
    }

    public synchronized void advanceDays(long days) {
        if (days < 0) {
            throw new IllegalArgumentException("The clock only moves forward");
        }
        instant = instant.plus(Duration.ofDays(days));
    }

    public LocalDate today() {
        return LocalDate.now(this);
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId newZone) {
        return new MutableClock(instant(), newZone);
    }

    @Override
    public synchronized Instant instant() {
        return instant;
    }
}
