package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class InvalidBookingTimeAlignmentException extends DomainException {

    public InvalidBookingTimeAlignmentException(int slotGranularityMinutes) {
        super(HttpStatus.BAD_REQUEST, "INVALID_TIME_ALIGNMENT",
                "Booking start and end time must be multiples of " + slotGranularityMinutes + " minutes");
    }
}
