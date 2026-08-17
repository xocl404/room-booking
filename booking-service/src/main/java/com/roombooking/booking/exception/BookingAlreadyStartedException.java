package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class BookingAlreadyStartedException extends DomainException {

    public BookingAlreadyStartedException() {
        super(HttpStatus.CONFLICT, "BOOKING_ALREADY_STARTED", "Only bookings starting in the future can be cancelled");
    }
}
