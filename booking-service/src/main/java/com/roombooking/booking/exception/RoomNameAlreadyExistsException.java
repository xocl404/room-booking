package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class RoomNameAlreadyExistsException extends DomainException {

    public RoomNameAlreadyExistsException(String name) {
        super(HttpStatus.CONFLICT, "ROOM_NAME_ALREADY_EXISTS", "Room name already exists: " + name);
    }
}
