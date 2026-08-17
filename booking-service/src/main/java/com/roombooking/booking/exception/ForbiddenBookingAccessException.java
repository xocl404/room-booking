package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenBookingAccessException extends DomainException {

    public ForbiddenBookingAccessException() {
        super(HttpStatus.FORBIDDEN, "FORBIDDEN", "You are not allowed to access this booking");
    }
}
