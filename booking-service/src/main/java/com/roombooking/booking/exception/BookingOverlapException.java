package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class BookingOverlapException extends DomainException {

    public BookingOverlapException(String message) {
        super(HttpStatus.CONFLICT, "BOOKING_OVERLAP", message);
    }
}
