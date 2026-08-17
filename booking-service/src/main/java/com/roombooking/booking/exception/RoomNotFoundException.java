package com.roombooking.booking.exception;

import java.util.UUID;
import org.springframework.http.HttpStatus;

public class RoomNotFoundException extends DomainException {

    public RoomNotFoundException(UUID roomId) {
        super(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "Room not found: " + roomId);
    }
}
