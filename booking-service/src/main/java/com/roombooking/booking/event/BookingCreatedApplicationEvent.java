package com.roombooking.booking.event;

import com.roombooking.booking.domain.Booking;

public record BookingCreatedApplicationEvent(Booking booking, String roomName) {
}
