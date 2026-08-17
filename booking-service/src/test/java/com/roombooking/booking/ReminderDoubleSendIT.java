package com.roombooking.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.roombooking.booking.domain.Booking;
import com.roombooking.booking.domain.Room;
import com.roombooking.booking.repository.BookingRepository;
import com.roombooking.booking.repository.RoomRepository;
import com.roombooking.booking.service.ReminderCaptureService;
import com.roombooking.events.booking.BookingReminderDue;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

class ReminderDoubleSendIT extends AbstractIntegrationTest {

    private static final int CONCURRENT_ATTEMPTS = 10;

    @Autowired
    private ReminderCaptureService reminderCaptureService;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @MockitoSpyBean
    private KafkaTemplate kafkaTemplate;

    @Test
    void exactlyOneOfManyConcurrentCaptureAttemptsPublishesTheReminder() throws InterruptedException {
        Room room = roomRepository.saveAndFlush(new Room("Reminder Room " + UUID.randomUUID(), 4));
        Instant start = Instant.now().plusSeconds(1800);
        Booking booking = bookingRepository.saveAndFlush(
                new Booking(room.getId(), UUID.randomUUID(), start, start.plusSeconds(1800), null, Instant.now()));
        UUID bookingId = booking.getId();

        ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_ATTEMPTS);
        CountDownLatch readyLatch = new CountDownLatch(CONCURRENT_ATTEMPTS);
        CountDownLatch startLatch = new CountDownLatch(1);

        for (int i = 0; i < CONCURRENT_ATTEMPTS; i++) {
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    reminderCaptureService.captureAndPublish(bookingId);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        readyLatch.await();
        startLatch.countDown();
        executor.shutdown();
        assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();

        assertThat(bookingRepository.findById(bookingId).orElseThrow().isReminderSent()).isTrue();

        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate, times(1)).send(anyString(), anyString(), payloadCaptor.capture());
        assertThat(payloadCaptor.getValue()).isInstanceOf(BookingReminderDue.class);
        assertThat(((BookingReminderDue) payloadCaptor.getValue()).bookingId()).isEqualTo(bookingId);
    }
}
