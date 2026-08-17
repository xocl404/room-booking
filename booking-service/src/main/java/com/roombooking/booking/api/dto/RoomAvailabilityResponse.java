package com.roombooking.booking.api.dto;

import java.util.List;
import java.util.UUID;

public record RoomAvailabilityResponse(UUID roomId, String roomName, List<FreeInterval> freeIntervals) {
}
