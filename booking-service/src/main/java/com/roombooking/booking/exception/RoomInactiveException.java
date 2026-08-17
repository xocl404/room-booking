package com.roombooking.booking.exception;

import java.util.UUID;
import org.springframework.http.HttpStatus;

public class RoomInactiveException extends DomainException {

    public RoomInactiveException(UUID roomId) {
        super(HttpStatus.CONFLICT, "ROOM_INACTIVE", "Room is deactivated: " + roomId);
    }
}
