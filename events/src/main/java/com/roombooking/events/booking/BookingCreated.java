package com.roombooking.events.booking;

import java.time.Instant;
import java.util.UUID;

public record BookingCreated(
        UUID eventId,
        Instant occurredAt,
        UUID bookingId,
        UUID userId,
        String roomName,
        Instant startTime,
        Instant endTime,
        String description) {
}
