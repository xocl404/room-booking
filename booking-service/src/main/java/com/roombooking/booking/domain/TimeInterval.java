package com.roombooking.booking.domain;

import java.time.Instant;

public record TimeInterval(Instant start, Instant end) {

    public TimeInterval {
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("start must be before end");
        }
    }

    public boolean overlaps(TimeInterval other) {
        return this.start.isBefore(other.end) && other.start.isBefore(this.end);
    }
}
