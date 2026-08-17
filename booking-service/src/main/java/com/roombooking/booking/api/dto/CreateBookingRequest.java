package com.roombooking.booking.api.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public record CreateBookingRequest(

        @NotNull
        UUID roomId,

        @NotNull
        Instant startTime,

        @NotNull
        Instant endTime,

        String description) {
}
