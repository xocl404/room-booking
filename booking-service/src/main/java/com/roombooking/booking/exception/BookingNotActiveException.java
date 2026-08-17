package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class BookingNotActiveException extends DomainException {

    public BookingNotActiveException() {
        super(HttpStatus.CONFLICT, "BOOKING_NOT_ACTIVE", "Only active bookings can be cancelled");
    }
}
