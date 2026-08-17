package com.roombooking.booking.exception;

import java.util.UUID;
import org.springframework.http.HttpStatus;

public class BookingNotFoundException extends DomainException {

    public BookingNotFoundException(UUID bookingId) {
        super(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found: " + bookingId);
    }
}
