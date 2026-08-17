package com.roombooking.booking.event;

import com.roombooking.booking.domain.Booking;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class BookingEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public BookingEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
    }

    public void publishBookingCreated(Booking booking, String roomName) {
        applicationEventPublisher.publishEvent(new BookingCreatedApplicationEvent(booking, roomName));
    }

    public void publishBookingCancelled(Booking booking, String roomName) {
        applicationEventPublisher.publishEvent(new BookingCancelledApplicationEvent(booking, roomName));
    }

    public void publishBookingReminderDue(Booking booking, String roomName) {
        applicationEventPublisher.publishEvent(new BookingReminderDueApplicationEvent(booking, roomName));
    }
}
