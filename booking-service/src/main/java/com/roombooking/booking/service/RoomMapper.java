package com.roombooking.booking.service;

import com.roombooking.booking.api.dto.RoomResponse;
import com.roombooking.booking.domain.Room;

final class RoomMapper {

    private RoomMapper() {
    }

    static RoomResponse toResponse(Room room) {
        return new RoomResponse(room.getId(), room.getName(), room.getCapacity(), room.isActive());
    }
}
