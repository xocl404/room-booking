package com.roombooking.booking.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.roombooking.booking.config.BookingProperties;
import com.roombooking.booking.domain.Booking;
import com.roombooking.booking.domain.BookingStatus;
import com.roombooking.booking.repository.BookingRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReminderSchedulerTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-06-10T08:00:00Z");

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private ReminderCaptureService reminderCaptureService;

    private ReminderScheduler reminderScheduler;

    @BeforeEach
    void setUp() {
        BookingProperties.Reminder reminderProperties = new BookingProperties.Reminder(60, 60000);
        BookingProperties properties = new BookingProperties(
                30, 30, 4, 30, 3, 15, 7, null, "Europe/Moscow", null, reminderProperties);
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        reminderScheduler = new ReminderScheduler(bookingRepository, reminderCaptureService, properties, clock);
    }

    @Test
    void capturesAndPublishesEveryCandidateFound() {
        Booking first = bookingWithId(UUID.randomUUID());
        Booking second = bookingWithId(UUID.randomUUID());
        when(bookingRepository.findReminderCandidates(
                        eq(BookingStatus.ACTIVE), eq(FIXED_NOW), eq(FIXED_NOW.plusSeconds(3600))))
                .thenReturn(List.of(first, second));

        reminderScheduler.sendDueReminders();

        verify(reminderCaptureService).captureAndPublish(first.getId());
        verify(reminderCaptureService).captureAndPublish(second.getId());
    }

    @Test
    void doesNothingWhenNoCandidatesAreDue() {
        when(bookingRepository.findReminderCandidates(any(), any(), any())).thenReturn(List.of());

        reminderScheduler.sendDueReminders();

        verify(reminderCaptureService, never()).captureAndPublish(any());
    }

    private Booking bookingWithId(UUID id) {
        Booking booking = new Booking(
                UUID.randomUUID(), UUID.randomUUID(),
                FIXED_NOW.plusSeconds(1800), FIXED_NOW.plusSeconds(3600), null, FIXED_NOW);
        booking.setId(id);
        return booking;
    }
}
