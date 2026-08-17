package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class BookingTooFarInFutureException extends DomainException {

    public BookingTooFarInFutureException(int maxAdvanceDays) {
        super(HttpStatus.BAD_REQUEST, "BOOKING_TOO_FAR_IN_FUTURE",
                "Booking start time must be no more than " + maxAdvanceDays + " days from now");
    }
}
