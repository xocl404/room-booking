package com.roombooking.booking.event;

import com.roombooking.booking.domain.Booking;

public record BookingReminderDueApplicationEvent(Booking booking, String roomName) {
}
