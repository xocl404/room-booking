package com.roombooking.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.roombooking.events.booking.BookingCreated;
import com.roombooking.notification.domain.Contact;
import com.roombooking.notification.domain.NotificationRecord;
import com.roombooking.notification.domain.NotificationStatus;
import com.roombooking.notification.repository.ContactRepository;
import com.roombooking.notification.repository.NotificationRecordRepository;
import com.roombooking.notification.service.NotificationSender;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class NotificationUnknownContactIT extends AbstractIntegrationTest {

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private NotificationRecordRepository notificationRecordRepository;

    @Autowired
    private ContactRepository contactRepository;

    @MockitoBean
    private NotificationSender notificationSender;

    @Test
    void bookingEventForUnknownContactIsRecordedAsFailedAndConsumerKeepsRunning() {
        UUID unknownUserId = UUID.randomUUID();
        BookingCreated unknownContactEvent = new BookingCreated(
                UUID.randomUUID(), Instant.now(), UUID.randomUUID(), unknownUserId, "Room X",
                Instant.now().plusSeconds(3600), Instant.now().plusSeconds(7200), null);

        kafkaTemplate.send("booking-events", unknownUserId.toString(), unknownContactEvent);

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            List<NotificationRecord> records = notificationRecordRepository.findAll();
            assertThat(records)
                    .filteredOn(record -> record.getUserId().equals(unknownUserId))
                    .hasSize(1)
                    .allSatisfy(record -> {
                        assertThat(record.getStatus()).isEqualTo(NotificationStatus.FAILED);
                        assertThat(record.getFailureReason()).contains("Unknown contact");
                    });
        });
        verify(notificationSender, never()).send(anyString(), anyString(), anyString());

        UUID knownUserId = UUID.randomUUID();
        contactRepository.save(new Contact(knownUserId, "known@example.com", "Known User"));
        BookingCreated knownContactEvent = new BookingCreated(
                UUID.randomUUID(), Instant.now(), UUID.randomUUID(), knownUserId, "Room Y",
                Instant.now().plusSeconds(3600), Instant.now().plusSeconds(7200), null);
        kafkaTemplate.send("booking-events", knownUserId.toString(), knownContactEvent);

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                verify(notificationSender, times(1)).send(eq("known@example.com"), anyString(), anyString()));
    }
}
