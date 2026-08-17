package com.roombooking.notification.event;

import com.roombooking.events.booking.BookingCancelled;
import com.roombooking.events.booking.BookingCreated;
import com.roombooking.events.booking.BookingReminderDue;
import com.roombooking.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@KafkaListener(topics = "${notification.kafka.booking-events-topic}")
public class BookingEventListener {

    private static final Logger log = LoggerFactory.getLogger(BookingEventListener.class);

    private final NotificationService notificationService;

    public BookingEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaHandler
    public void onBookingCreated(BookingCreated event) {
        notificationService.handleBookingCreated(event);
    }

    @KafkaHandler
    public void onBookingCancelled(BookingCancelled event) {
        notificationService.handleBookingCancelled(event);
    }

    @KafkaHandler
    public void onBookingReminderDue(BookingReminderDue event) {
        notificationService.handleBookingReminderDue(event);
    }

    @KafkaHandler(isDefault = true)
    public void onUnknownEvent(Object event) {
        log.warn("Unrecognized booking event type: {}", event.getClass());
    }
}
