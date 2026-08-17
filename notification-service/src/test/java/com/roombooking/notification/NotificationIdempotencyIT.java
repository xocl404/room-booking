package com.roombooking.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.roombooking.events.user.UserRegistered;
import com.roombooking.notification.domain.NotificationRecord;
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

class NotificationIdempotencyIT extends AbstractIntegrationTest {

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private NotificationRecordRepository notificationRecordRepository;

    @MockitoBean
    private NotificationSender notificationSender;

    @Test
    void sameEventDeliveredTwiceProducesExactlyOneEmail() {
        UUID eventId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UserRegistered event = new UserRegistered(eventId, Instant.now(), userId, "dup@example.com", "Dup User");

        kafkaTemplate.send("user-events", userId.toString(), event);

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                verify(notificationSender, times(1)).send(eq("dup@example.com"), anyString(), anyString()));

        kafkaTemplate.send("user-events", userId.toString(), event);

        await().during(Duration.ofSeconds(3)).atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            verify(notificationSender, times(1)).send(eq("dup@example.com"), anyString(), anyString());
            List<NotificationRecord> records = notificationRecordRepository.findAll();
            assertThat(records).filteredOn(record -> record.getUserId().equals(userId)).hasSize(1);
        });
    }
}
