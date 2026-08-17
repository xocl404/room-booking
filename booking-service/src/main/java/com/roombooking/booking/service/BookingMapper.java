package com.roombooking.booking.service;

import com.roombooking.booking.api.dto.BookingResponse;
import com.roombooking.booking.domain.Booking;

final class BookingMapper {

    private BookingMapper() {
    }

    static BookingResponse toResponse(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getRoomId(),
                booking.getUserId(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getDescription(),
                booking.getStatus(),
                booking.isReminderSent(),
                booking.getCreatedAt());
    }
}
