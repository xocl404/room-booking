package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class InvalidTimeRangeException extends DomainException {

    public InvalidTimeRangeException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", message);
    }
}
