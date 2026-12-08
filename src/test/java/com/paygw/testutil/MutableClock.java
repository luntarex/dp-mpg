package com.paygw.testutil;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/** Test-only clock whose instant can be advanced to simulate time passing. */
public class MutableClock extends Clock {

    private Instant instant;
    private final ZoneId zone;

    public MutableClock(Instant instant, ZoneId zone) {
        this.instant = instant;
        this.zone = zone;
    }

    public static MutableClock startingAt(Instant instant) {
        return new MutableClock(instant, ZoneId.systemDefault());
    }

    public void advance(java.time.Duration duration) {
        this.instant = this.instant.plus(duration);
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return new MutableClock(instant, zone);
    }

    @Override
    public Instant instant() {
        return instant;
    }
}
