package com.roombooking.events.booking;

import java.time.Instant;
import java.util.UUID;

public record BookingReminderDue(
        UUID eventId, Instant occurredAt, UUID bookingId, UUID userId, String roomName, Instant startTime) {
}
