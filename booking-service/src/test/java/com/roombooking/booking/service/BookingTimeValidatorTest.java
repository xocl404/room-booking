package com.roombooking.booking.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.roombooking.booking.config.BookingProperties;
import com.roombooking.booking.exception.BookingInPastException;
import com.roombooking.booking.exception.BookingTooFarInFutureException;
import com.roombooking.booking.exception.InvalidBookingDurationException;
import com.roombooking.booking.exception.InvalidBookingTimeAlignmentException;
import com.roombooking.booking.exception.OutsideWorkingHoursException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookingTimeValidatorTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-06-01T09:00:00Z");

    private BookingTimeValidator validator;

    @BeforeEach
    void setUp() {
        BookingProperties properties = new BookingProperties(
                30, 30, 4, 30, 3, 15, 7,
                new BookingProperties.WorkingHours(LocalTime.of(8, 0), LocalTime.of(22, 0)),
                "Europe/Moscow",
                new BookingProperties.Kafka("booking-events"),
                new BookingProperties.Reminder(60, 60000));
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        validator = new BookingTimeValidator(properties, clock, ZoneId.of("Europe/Moscow"));
    }

    @Test
    void acceptsWellFormedBookingWithinWorkingHours() {
        Instant start = Instant.parse("2026-06-10T05:00:00Z");
        Instant end = Instant.parse("2026-06-10T06:00:00Z");

        assertThatCode(() -> validator.validate(start, end)).doesNotThrowAnyException();
    }

    @Test
    void rejectsStartTimeNotAlignedToSlotGranularity() {
        Instant start = FIXED_NOW.plusSeconds(37 * 60);
        Instant end = start.plusSeconds(3600);

        assertThatThrownBy(() -> validator.validate(start, end))
                .isInstanceOf(InvalidBookingTimeAlignmentException.class);
    }

    @Test
    void rejectsEndTimeNotAlignedToSlotGranularity() {
        Instant start = FIXED_NOW.plusSeconds(1800);
        Instant end = start.plusSeconds(37 * 60);

        assertThatThrownBy(() -> validator.validate(start, end))
                .isInstanceOf(InvalidBookingTimeAlignmentException.class);
    }

    @Test
    void rejectsDurationShorterThanMinimum() {
        Instant start = FIXED_NOW.plusSeconds(1800);

        assertThatThrownBy(() -> validator.validate(start, start))
                .isInstanceOf(InvalidBookingDurationException.class);
    }

    @Test
    void acceptsDurationExactlyAtMinimumBoundary() {
        Instant start = Instant.parse("2026-06-10T05:00:00Z");
        Instant end = start.plusSeconds(1800);

        assertThatCode(() -> validator.validate(start, end)).doesNotThrowAnyException();
    }

    @Test
    void acceptsDurationExactlyAtMaximumBoundary() {
        Instant start = Instant.parse("2026-06-10T05:00:00Z");
        Instant end = start.plusSeconds(4 * 3600);

        assertThatCode(() -> validator.validate(start, end)).doesNotThrowAnyException();
    }

    @Test
    void rejectsDurationLongerThanMaximum() {
        Instant start = FIXED_NOW.plusSeconds(1800);
        Instant end = start.plusSeconds(4 * 3600 + 1800);

        assertThatThrownBy(() -> validator.validate(start, end))
                .isInstanceOf(InvalidBookingDurationException.class);
    }

    @Test
    void acceptsStartTimeExactlyNow() {
        Instant end = FIXED_NOW.plusSeconds(3600);

        assertThatCode(() -> validator.validate(FIXED_NOW, end)).doesNotThrowAnyException();
    }

    @Test
    void rejectsStartTimeInThePast() {
        Instant start = FIXED_NOW.minusSeconds(1800);
        Instant end = start.plusSeconds(3600);

        assertThatThrownBy(() -> validator.validate(start, end))
                .isInstanceOf(BookingInPastException.class);
    }

    @Test
    void acceptsStartTimeExactlyAtMaxAdvanceBoundary() {
        Instant start = FIXED_NOW.plusSeconds(30L * 24 * 3600);
        Instant end = start.plusSeconds(3600);

        assertThatCode(() -> validator.validate(start, end)).doesNotThrowAnyException();
    }

    @Test
    void rejectsStartTimeBeyondMaxAdvanceBoundary() {
        Instant start = FIXED_NOW.plusSeconds(30L * 24 * 3600).plusSeconds(1800);
        Instant end = start.plusSeconds(3600);

        assertThatThrownBy(() -> validator.validate(start, end))
                .isInstanceOf(BookingTooFarInFutureException.class);
    }

    @Test
    void acceptsStartTimeExactlyAtOpeningBoundary() {
        Instant start = Instant.parse("2026-06-10T05:00:00Z");
        Instant end = start.plusSeconds(3600);

        assertThatCode(() -> validator.validate(start, end)).doesNotThrowAnyException();
    }

    @Test
    void acceptsEndTimeExactlyAtClosingBoundary() {
        Instant start = Instant.parse("2026-06-10T18:00:00Z");
        Instant end = Instant.parse("2026-06-10T19:00:00Z");

        assertThatCode(() -> validator.validate(start, end)).doesNotThrowAnyException();
    }

    @Test
    void rejectsBookingStartingBeforeOpeningTime() {
        Instant start = Instant.parse("2026-06-10T04:30:00Z");
        Instant end = Instant.parse("2026-06-10T05:30:00Z");

        assertThatThrownBy(() -> validator.validate(start, end))
                .isInstanceOf(OutsideWorkingHoursException.class);
    }

    @Test
    void rejectsBookingEndingAfterClosingTime() {
        Instant start = Instant.parse("2026-06-10T18:30:00Z");
        Instant end = Instant.parse("2026-06-10T19:30:00Z");

        assertThatThrownBy(() -> validator.validate(start, end))
                .isInstanceOf(OutsideWorkingHoursException.class);
    }
}
