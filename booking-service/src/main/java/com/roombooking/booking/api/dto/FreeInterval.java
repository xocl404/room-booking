package com.roombooking.booking.api.dto;

import java.time.Instant;

public record FreeInterval(Instant start, Instant end) {
}
