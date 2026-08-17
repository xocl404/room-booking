package com.roombooking.booking.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.roombooking.booking.domain.TimeInterval;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class AvailabilityCalculatorTest {

    private static final TimeInterval WORKING_HOURS_WINDOW =
            new TimeInterval(Instant.parse("2026-06-10T05:00:00Z"), Instant.parse("2026-06-10T19:00:00Z"));
    private static final Duration MINIMUM_FREE_DURATION = Duration.ofMinutes(30);

    private final AvailabilityCalculator calculator = new AvailabilityCalculator();

    @Test
    void emptyDayIsEntirelyFree() {
        List<TimeInterval> freeIntervals =
                calculator.computeFreeIntervals(WORKING_HOURS_WINDOW, List.of(), MINIMUM_FREE_DURATION);

        assertThat(freeIntervals).containsExactly(WORKING_HOURS_WINDOW);
    }

    @Test
    void fullyBookedDayHasNoFreeIntervals() {
        List<TimeInterval> busyIntervals = List.of(WORKING_HOURS_WINDOW);

        List<TimeInterval> freeIntervals =
                calculator.computeFreeIntervals(WORKING_HOURS_WINDOW, busyIntervals, MINIMUM_FREE_DURATION);

        assertThat(freeIntervals).isEmpty();
    }

    @Test
    void leftoverShorterThanMinimumDurationIsDropped() {
        TimeInterval busy = new TimeInterval(
                Instant.parse("2026-06-10T05:00:00Z"), Instant.parse("2026-06-10T18:45:00Z"));

        List<TimeInterval> freeIntervals =
                calculator.computeFreeIntervals(WORKING_HOURS_WINDOW, List.of(busy), MINIMUM_FREE_DURATION);

        assertThat(freeIntervals).isEmpty();
    }

    @Test
    void twoAdjacentBookingsLeaveNoGapBetweenThem() {
        TimeInterval firstBooking = new TimeInterval(
                Instant.parse("2026-06-10T06:00:00Z"), Instant.parse("2026-06-10T07:00:00Z"));
        TimeInterval secondBooking = new TimeInterval(
                Instant.parse("2026-06-10T07:00:00Z"), Instant.parse("2026-06-10T08:00:00Z"));

        List<TimeInterval> freeIntervals = calculator.computeFreeIntervals(
                WORKING_HOURS_WINDOW, List.of(firstBooking, secondBooking), MINIMUM_FREE_DURATION);

        assertThat(freeIntervals).containsExactly(
                new TimeInterval(Instant.parse("2026-06-10T05:00:00Z"), Instant.parse("2026-06-10T06:00:00Z")),
                new TimeInterval(Instant.parse("2026-06-10T08:00:00Z"), Instant.parse("2026-06-10T19:00:00Z")));
    }
}
