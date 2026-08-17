package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class BookingInPastException extends DomainException {

    public BookingInPastException() {
        super(HttpStatus.BAD_REQUEST, "BOOKING_IN_PAST", "Booking start time must not be in the past");
    }
}
