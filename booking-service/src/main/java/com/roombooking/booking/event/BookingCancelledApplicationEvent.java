package com.roombooking.booking.event;

import com.roombooking.booking.domain.Booking;

public record BookingCancelledApplicationEvent(Booking booking, String roomName) {
}
