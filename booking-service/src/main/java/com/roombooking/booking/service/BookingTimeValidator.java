package com.roombooking.booking.service;

import com.roombooking.booking.config.BookingProperties;
import com.roombooking.booking.exception.BookingInPastException;
import com.roombooking.booking.exception.BookingTooFarInFutureException;
import com.roombooking.booking.exception.InvalidBookingDurationException;
import com.roombooking.booking.exception.InvalidBookingTimeAlignmentException;
import com.roombooking.booking.exception.OutsideWorkingHoursException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.springframework.stereotype.Component;

@Component
public class BookingTimeValidator {

    private final BookingProperties bookingProperties;
    private final Clock clock;
    private final ZoneId workspaceZoneId;

    public BookingTimeValidator(BookingProperties bookingProperties, Clock clock, ZoneId workspaceZoneId) {
        this.bookingProperties = bookingProperties;
        this.clock = clock;
        this.workspaceZoneId = workspaceZoneId;
    }

    public void validate(Instant startTime, Instant endTime) {
        validateSlotAlignment(startTime, endTime);
        validateDuration(startTime, endTime);
        validateNotInPast(startTime);
        validateNotTooFarInFuture(startTime);
        validateWithinWorkingHours(startTime, endTime);
    }

    private void validateSlotAlignment(Instant startTime, Instant endTime) {
        long granularitySeconds = bookingProperties.slotGranularityMinutes() * 60L;
        if (!isAligned(startTime, granularitySeconds) || !isAligned(endTime, granularitySeconds)) {
            throw new InvalidBookingTimeAlignmentException(bookingProperties.slotGranularityMinutes());
        }
    }

    private boolean isAligned(Instant instant, long granularitySeconds) {
        return instant.getNano() == 0 && instant.getEpochSecond() % granularitySeconds == 0;
    }

    private void validateDuration(Instant startTime, Instant endTime) {
        Duration duration = Duration.between(startTime, endTime);
        Duration minDuration = Duration.ofMinutes(bookingProperties.minDurationMinutes());
        Duration maxDuration = Duration.ofHours(bookingProperties.maxDurationHours());
        if (duration.compareTo(minDuration) < 0 || duration.compareTo(maxDuration) > 0) {
            throw new InvalidBookingDurationException(
                    bookingProperties.minDurationMinutes(), bookingProperties.maxDurationHours());
        }
    }

    private void validateNotInPast(Instant startTime) {
        if (startTime.isBefore(clock.instant())) {
            throw new BookingInPastException();
        }
    }

    private void validateNotTooFarInFuture(Instant startTime) {
        Instant latestAllowedStart = clock.instant().plus(Duration.ofDays(bookingProperties.maxAdvanceDays()));
        if (startTime.isAfter(latestAllowedStart)) {
            throw new BookingTooFarInFutureException(bookingProperties.maxAdvanceDays());
        }
    }

    private void validateWithinWorkingHours(Instant startTime, Instant endTime) {
        ZonedDateTime zonedStart = startTime.atZone(workspaceZoneId);
        ZonedDateTime zonedEnd = endTime.atZone(workspaceZoneId);
        var workingHours = bookingProperties.workingHours();
        boolean sameDay = zonedStart.toLocalDate().equals(zonedEnd.toLocalDate());
        boolean startsBeforeOpening = zonedStart.toLocalTime().isBefore(workingHours.start());
        boolean endsAfterClosing = zonedEnd.toLocalTime().isAfter(workingHours.end());
        if (!sameDay || startsBeforeOpening || endsAfterClosing) {
            throw new OutsideWorkingHoursException(workingHours.start().toString(), workingHours.end().toString());
        }
    }
}
