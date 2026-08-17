package com.roombooking.booking.api.dto;

import com.roombooking.booking.domain.BookingStatus;
import java.time.Instant;
import java.util.UUID;

public record BookingResponse(
        UUID id,
        UUID roomId,
        UUID userId,
        Instant startTime,
        Instant endTime,
        String description,
        BookingStatus status,
        boolean reminderSent,
        Instant createdAt) {
}
