package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class AvailabilityPeriodTooLongException extends DomainException {

    public AvailabilityPeriodTooLongException(int maxDays) {
        super(HttpStatus.BAD_REQUEST, "AVAILABILITY_PERIOD_TOO_LONG",
                "Availability period must not exceed " + maxDays + " days");
    }
}
