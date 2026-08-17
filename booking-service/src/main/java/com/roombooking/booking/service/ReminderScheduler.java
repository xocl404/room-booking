package com.roombooking.booking.service;

import com.roombooking.booking.config.BookingProperties;
import com.roombooking.booking.domain.Booking;
import com.roombooking.booking.domain.BookingStatus;
import com.roombooking.booking.repository.BookingRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReminderScheduler {

    private final BookingRepository bookingRepository;
    private final ReminderCaptureService reminderCaptureService;
    private final BookingProperties bookingProperties;
    private final Clock clock;

    public ReminderScheduler(
            BookingRepository bookingRepository,
            ReminderCaptureService reminderCaptureService,
            BookingProperties bookingProperties,
            Clock clock) {
        this.bookingRepository = bookingRepository;
        this.reminderCaptureService = reminderCaptureService;
        this.bookingProperties = bookingProperties;
        this.clock = clock;
    }

    @Scheduled(fixedRateString = "${booking.reminder.scan-interval-ms}")
    public void sendDueReminders() {
        Instant now = clock.instant();
        Instant dueBy = now.plus(Duration.ofMinutes(bookingProperties.reminder().windowMinutes()));
        for (Booking candidate : bookingRepository.findReminderCandidates(BookingStatus.ACTIVE, now, dueBy)) {
            reminderCaptureService.captureAndPublish(candidate.getId());
        }
    }
}
