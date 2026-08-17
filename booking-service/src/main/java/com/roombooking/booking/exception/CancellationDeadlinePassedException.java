package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class CancellationDeadlinePassedException extends DomainException {

    public CancellationDeadlinePassedException(int cancellationCutoffMinutes) {
        super(HttpStatus.CONFLICT, "CANCELLATION_DEADLINE_PASSED",
                "Booking can only be cancelled at least " + cancellationCutoffMinutes + " minutes before its start");
    }
}
