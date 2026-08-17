package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class InvalidBookingDurationException extends DomainException {

    public InvalidBookingDurationException(int minDurationMinutes, int maxDurationHours) {
        super(HttpStatus.BAD_REQUEST, "INVALID_DURATION",
                "Booking duration must be between " + minDurationMinutes + " minutes and " + maxDurationHours
                        + " hours");
    }
}
