package com.roombooking.booking.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.roombooking.booking.domain.Booking;
import com.roombooking.booking.domain.Room;
import com.roombooking.booking.event.BookingEventPublisher;
import com.roombooking.booking.repository.BookingRepository;
import com.roombooking.booking.repository.RoomRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReminderCaptureServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private BookingEventPublisher bookingEventPublisher;

    private ReminderCaptureService reminderCaptureService;

    @BeforeEach
    void setUp() {
        reminderCaptureService = new ReminderCaptureService(bookingRepository, roomRepository, bookingEventPublisher);
    }

    @Test
    void publishesReminderWhenCaptureSucceeds() {
        UUID bookingId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        Booking booking = new Booking(
                roomId, UUID.randomUUID(), Instant.now(), Instant.now().plusSeconds(1800), null, Instant.now());
        Room room = new Room("Room A", 4);
        when(bookingRepository.captureReminder(bookingId)).thenReturn(1);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(roomRepository.findById(roomId)).thenReturn(Optional.of(room));

        reminderCaptureService.captureAndPublish(bookingId);

        verify(bookingEventPublisher).publishBookingReminderDue(eq(booking), eq("Room A"));
    }

    @Test
    void skipsSilentlyWhenAnotherInstanceAlreadyCapturedIt() {
        UUID bookingId = UUID.randomUUID();
        when(bookingRepository.captureReminder(bookingId)).thenReturn(0);

        reminderCaptureService.captureAndPublish(bookingId);

        verify(bookingRepository, never()).findById(any());
        verify(bookingEventPublisher, never()).publishBookingReminderDue(any(), any());
    }
}
