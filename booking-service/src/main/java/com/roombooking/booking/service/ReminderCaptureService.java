package com.roombooking.booking.service;

import com.roombooking.booking.domain.Booking;
import com.roombooking.booking.domain.Room;
import com.roombooking.booking.event.BookingEventPublisher;
import com.roombooking.booking.exception.BookingNotFoundException;
import com.roombooking.booking.exception.RoomNotFoundException;
import com.roombooking.booking.repository.BookingRepository;
import com.roombooking.booking.repository.RoomRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderCaptureService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final BookingEventPublisher bookingEventPublisher;

    public ReminderCaptureService(
            BookingRepository bookingRepository,
            RoomRepository roomRepository,
            BookingEventPublisher bookingEventPublisher) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.bookingEventPublisher = bookingEventPublisher;
    }

    @Transactional
    public void captureAndPublish(UUID bookingId) {
        if (bookingRepository.captureReminder(bookingId) == 0) {
            return;
        }
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));
        Room room = roomRepository.findById(booking.getRoomId())
                .orElseThrow(() -> new RoomNotFoundException(booking.getRoomId()));
        bookingEventPublisher.publishBookingReminderDue(booking, room.getName());
    }
}
