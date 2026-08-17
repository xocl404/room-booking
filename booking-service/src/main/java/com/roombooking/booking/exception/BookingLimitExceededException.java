package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class BookingLimitExceededException extends DomainException {

    public BookingLimitExceededException(int maxActiveBookingsPerUser) {
        super(HttpStatus.CONFLICT, "BOOKING_LIMIT_EXCEEDED",
                "User already has " + maxActiveBookingsPerUser + " active future bookings");
    }
}
