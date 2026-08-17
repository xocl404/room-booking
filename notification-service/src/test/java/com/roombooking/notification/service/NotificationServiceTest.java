package com.roombooking.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.roombooking.events.booking.BookingCreated;
import com.roombooking.events.user.UserRegistered;
import com.roombooking.notification.config.NotificationProperties;
import com.roombooking.notification.domain.Contact;
import com.roombooking.notification.domain.NotificationRecord;
import com.roombooking.notification.domain.NotificationStatus;
import com.roombooking.notification.repository.ContactRepository;
import com.roombooking.notification.repository.NotificationRecordRepository;
import com.roombooking.notification.repository.ProcessedEventRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-06-01T10:00:00Z");

    @Mock
    private ProcessedEventRepository processedEventRepository;

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private NotificationRecordRepository notificationRecordRepository;

    @Mock
    private NotificationSender notificationSender;

    @Mock
    private EmailTemplateRenderer templateRenderer;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        NotificationProperties properties = new NotificationProperties(
                new NotificationProperties.Mail("noreply@roombooking.local"),
                new NotificationProperties.Retry(3, Duration.ofMillis(1)),
                "Europe/Moscow",
                new NotificationProperties.Kafka("user-events", "booking-events"));
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        notificationService = new NotificationService(
                processedEventRepository, contactRepository, notificationRecordRepository,
                notificationSender, templateRenderer, properties, clock);
    }

    @Test
    void handleUserRegisteredSavesContactAndSendsWelcomeEmail() {
        UserRegistered event = new UserRegistered(
                UUID.randomUUID(), FIXED_NOW, UUID.randomUUID(), "alice@example.com", "Alice");
        when(templateRenderer.renderWelcome("Alice")).thenReturn("<html>welcome</html>");

        notificationService.handleUserRegistered(event);

        ArgumentCaptor<Contact> contactCaptor = ArgumentCaptor.forClass(Contact.class);
        verify(contactRepository).save(contactCaptor.capture());
        assertThat(contactCaptor.getValue().getUserId()).isEqualTo(event.userId());
        assertThat(contactCaptor.getValue().getEmail()).isEqualTo("alice@example.com");
        assertThat(contactCaptor.getValue().getName()).isEqualTo("Alice");
        verify(notificationSender).send("alice@example.com", "Добро пожаловать", "<html>welcome</html>");

        ArgumentCaptor<NotificationRecord> captor = ArgumentCaptor.forClass(NotificationRecord.class);
        verify(notificationRecordRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(captor.getValue().getAttempts()).isEqualTo(1);
    }

    @Test
    void duplicateEventIsIgnoredSilently() {
        UserRegistered event = new UserRegistered(
                UUID.randomUUID(), FIXED_NOW, UUID.randomUUID(), "alice@example.com", "Alice");
        when(processedEventRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        notificationService.handleUserRegistered(event);

        verify(contactRepository, never()).save(any());
        verify(notificationSender, never()).send(anyString(), anyString(), anyString());
        verify(notificationRecordRepository, never()).save(any());
    }

    @Test
    void unknownContactProducesFailedRecordWithoutSending() {
        BookingCreated event = new BookingCreated(
                UUID.randomUUID(), FIXED_NOW, UUID.randomUUID(), UUID.randomUUID(), "Room A",
                FIXED_NOW.plusSeconds(3600), FIXED_NOW.plusSeconds(7200), null);
        when(contactRepository.findById(event.userId())).thenReturn(Optional.empty());

        notificationService.handleBookingCreated(event);

        verify(notificationSender, never()).send(anyString(), anyString(), anyString());
        ArgumentCaptor<NotificationRecord> captor = ArgumentCaptor.forClass(NotificationRecord.class);
        verify(notificationRecordRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(captor.getValue().getAttempts()).isZero();
        assertThat(captor.getValue().getFailureReason()).contains("Unknown contact");
    }

    @Test
    void sendingSucceedsAfterOneFailedAttempt() {
        UUID userId = UUID.randomUUID();
        Contact contact = new Contact(userId, "bob@example.com", "Bob");
        BookingCreated event = new BookingCreated(
                UUID.randomUUID(), FIXED_NOW, UUID.randomUUID(), userId, "Room A",
                FIXED_NOW.plusSeconds(3600), FIXED_NOW.plusSeconds(7200), null);
        when(contactRepository.findById(userId)).thenReturn(Optional.of(contact));
        when(templateRenderer.renderBookingConfirmation(any(), any(), any(), any())).thenReturn("<html/>");

        org.mockito.Mockito.doThrow(new NotificationSendException("smtp down", new RuntimeException()))
                .doNothing()
                .when(notificationSender)
                .send(anyString(), anyString(), anyString());

        notificationService.handleBookingCreated(event);

        verify(notificationSender, times(2)).send(anyString(), anyString(), anyString());
        ArgumentCaptor<NotificationRecord> captor = ArgumentCaptor.forClass(NotificationRecord.class);
        verify(notificationRecordRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(captor.getValue().getAttempts()).isEqualTo(2);
    }

    @Test
    void marksAsFailedAfterExhaustingAllRetries() {
        UUID userId = UUID.randomUUID();
        Contact contact = new Contact(userId, "bob@example.com", "Bob");
        BookingCreated event = new BookingCreated(
                UUID.randomUUID(), FIXED_NOW, UUID.randomUUID(), userId, "Room A",
                FIXED_NOW.plusSeconds(3600), FIXED_NOW.plusSeconds(7200), null);
        when(contactRepository.findById(userId)).thenReturn(Optional.of(contact));
        when(templateRenderer.renderBookingConfirmation(any(), any(), any(), any())).thenReturn("<html/>");
        org.mockito.Mockito.doThrow(new NotificationSendException("smtp down", new RuntimeException()))
                .when(notificationSender)
                .send(anyString(), anyString(), anyString());

        notificationService.handleBookingCreated(event);

        verify(notificationSender, times(3)).send(anyString(), anyString(), anyString());
        ArgumentCaptor<NotificationRecord> captor = ArgumentCaptor.forClass(NotificationRecord.class);
        verify(notificationRecordRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(captor.getValue().getAttempts()).isEqualTo(3);
        assertThat(captor.getValue().getFailureReason()).isEqualTo("smtp down");
    }

    @Test
    void rejectsListingNotificationsWithoutAdminRole() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> notificationService.findAll(false, null))
                .isInstanceOf(com.roombooking.notification.exception.AdminAccessRequiredException.class);
    }
}
