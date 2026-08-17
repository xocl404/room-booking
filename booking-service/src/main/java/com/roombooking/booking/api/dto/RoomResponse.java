package com.roombooking.booking.api.dto;

import java.util.UUID;

public record RoomResponse(UUID id, String name, int capacity, boolean active) {
}
