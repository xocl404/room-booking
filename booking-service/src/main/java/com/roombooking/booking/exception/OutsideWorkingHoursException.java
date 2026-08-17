package com.roombooking.booking.exception;

import org.springframework.http.HttpStatus;

public class OutsideWorkingHoursException extends DomainException {

    public OutsideWorkingHoursException(String workingHoursStart, String workingHoursEnd) {
        super(HttpStatus.BAD_REQUEST, "OUTSIDE_WORKING_HOURS",
                "Booking must fit within working hours " + workingHoursStart + "-" + workingHoursEnd);
    }
}
