package com.roombooking.booking.event;

import com.roombooking.booking.config.BookingProperties;
import com.roombooking.booking.domain.Booking;
import com.roombooking.events.booking.BookingCancelled;
import com.roombooking.events.booking.BookingCreated;
import com.roombooking.events.booking.BookingReminderDue;
import java.time.Clock;
import java.util.UUID;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class BookingKafkaEventListener {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final BookingProperties bookingProperties;
    private final Clock clock;

    public BookingKafkaEventListener(
            KafkaTemplate<String, Object> kafkaTemplate, BookingProperties bookingProperties, Clock clock) {
        this.kafkaTemplate = kafkaTemplate;
        this.bookingProperties = bookingProperties;
        this.clock = clock;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingCreated(BookingCreatedApplicationEvent event) {
        Booking booking = event.booking();
        BookingCreated payload = new BookingCreated(
                UUID.randomUUID(),
                clock.instant(),
                booking.getId(),
                booking.getUserId(),
                event.roomName(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getDescription());
        send(booking.getUserId(), payload);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingCancelled(BookingCancelledApplicationEvent event) {
        Booking booking = event.booking();
        BookingCancelled payload = new BookingCancelled(
                UUID.randomUUID(),
                clock.instant(),
                booking.getId(),
                booking.getUserId(),
                event.roomName(),
                booking.getStartTime());
        send(booking.getUserId(), payload);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingReminderDue(BookingReminderDueApplicationEvent event) {
        Booking booking = event.booking();
        BookingReminderDue payload = new BookingReminderDue(
                UUID.randomUUID(),
                clock.instant(),
                booking.getId(),
                booking.getUserId(),
                event.roomName(),
                booking.getStartTime());
        send(booking.getUserId(), payload);
    }

    private void send(UUID userId, Object payload) {
        kafkaTemplate.send(bookingProperties.kafka().bookingEventsTopic(), userId.toString(), payload);
    }
}
