package com.roombooking.notification.service;

import com.roombooking.events.booking.BookingCancelled;
import com.roombooking.events.booking.BookingCreated;
import com.roombooking.events.booking.BookingReminderDue;
import com.roombooking.events.user.UserRegistered;
import com.roombooking.notification.api.dto.NotificationResponse;
import com.roombooking.notification.config.NotificationProperties;
import com.roombooking.notification.domain.Contact;
import com.roombooking.notification.domain.NotificationRecord;
import com.roombooking.notification.domain.NotificationStatus;
import com.roombooking.notification.domain.NotificationType;
import com.roombooking.notification.domain.ProcessedEvent;
import com.roombooking.notification.exception.AdminAccessRequiredException;
import com.roombooking.notification.repository.ContactRepository;
import com.roombooking.notification.repository.NotificationRecordRepository;
import com.roombooking.notification.repository.ProcessedEventRepository;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final ProcessedEventRepository processedEventRepository;
    private final ContactRepository contactRepository;
    private final NotificationRecordRepository notificationRecordRepository;
    private final NotificationSender notificationSender;
    private final EmailTemplateRenderer templateRenderer;
    private final NotificationProperties notificationProperties;
    private final Clock clock;

    public NotificationService(
            ProcessedEventRepository processedEventRepository,
            ContactRepository contactRepository,
            NotificationRecordRepository notificationRecordRepository,
            NotificationSender notificationSender,
            EmailTemplateRenderer templateRenderer,
            NotificationProperties notificationProperties,
            Clock clock) {
        this.processedEventRepository = processedEventRepository;
        this.contactRepository = contactRepository;
        this.notificationRecordRepository = notificationRecordRepository;
        this.notificationSender = notificationSender;
        this.templateRenderer = templateRenderer;
        this.notificationProperties = notificationProperties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> findAll(boolean isAdmin, NotificationStatus status) {
        if (!isAdmin) {
            throw new AdminAccessRequiredException();
        }
        List<NotificationRecord> records = status != null
                ? notificationRecordRepository.findByStatusOrderByOccurredAtDesc(status)
                : notificationRecordRepository.findAllByOrderByOccurredAtDesc();
        return records.stream().map(NotificationMapper::toResponse).toList();
    }

    public void handleUserRegistered(UserRegistered event) {
        if (!claimEvent(event.eventId())) {
            return;
        }
        contactRepository.save(new Contact(event.userId(), event.email(), event.name()));
        sendAndRecord(event.userId(), event.email(), NotificationType.WELCOME,
                "Добро пожаловать", () -> templateRenderer.renderWelcome(event.name()));
    }

    public void handleBookingCreated(BookingCreated event) {
        if (!claimEvent(event.eventId())) {
            return;
        }
        sendForUser(event.userId(), NotificationType.BOOKING_CONFIRMATION, "Бронь подтверждена",
                () -> templateRenderer.renderBookingConfirmation(
                        event.roomName(), event.startTime(), event.endTime(), event.description()));
    }

    public void handleBookingCancelled(BookingCancelled event) {
        if (!claimEvent(event.eventId())) {
            return;
        }
        sendForUser(event.userId(), NotificationType.BOOKING_CANCELLATION, "Бронь отменена",
                () -> templateRenderer.renderBookingCancellation(event.roomName(), event.startTime()));
    }

    public void handleBookingReminderDue(BookingReminderDue event) {
        if (!claimEvent(event.eventId())) {
            return;
        }
        sendForUser(event.userId(), NotificationType.BOOKING_REMINDER, "Скоро начало брони",
                () -> templateRenderer.renderBookingReminder(event.roomName(), event.startTime()));
    }

    private boolean claimEvent(UUID eventId) {
        try {
            processedEventRepository.saveAndFlush(new ProcessedEvent(eventId, clock.instant()));
            return true;
        } catch (DataIntegrityViolationException exception) {
            log.debug("Event {} already processed, ignoring duplicate delivery", eventId);
            return false;
        }
    }

    private void sendForUser(UUID userId, NotificationType type, String subject, Supplier<String> htmlSupplier) {
        Optional<Contact> contact = contactRepository.findById(userId);
        if (contact.isEmpty()) {
            saveRecord(userId, null, type, NotificationStatus.FAILED, 0, "Unknown contact for user " + userId);
            return;
        }
        sendAndRecord(userId, contact.get().getEmail(), type, subject, htmlSupplier);
    }

    private void sendAndRecord(
            UUID userId, String recipientEmail, NotificationType type, String subject, Supplier<String> htmlSupplier) {
        int maxAttempts = notificationProperties.retry().maxAttempts();
        Duration backoff = notificationProperties.retry().initialBackoff();
        String html = htmlSupplier.get();

        String lastFailureReason = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                notificationSender.send(recipientEmail, subject, html);
                saveRecord(userId, recipientEmail, type, NotificationStatus.SENT, attempt, null);
                return;
            } catch (NotificationSendException exception) {
                lastFailureReason = exception.getMessage();
                log.warn(
                        "Attempt {}/{} to send {} to {} failed: {}",
                        attempt, maxAttempts, type, recipientEmail, lastFailureReason);
                if (attempt < maxAttempts) {
                    sleep(backoff.multipliedBy(1L << (attempt - 1)));
                }
            }
        }
        saveRecord(userId, recipientEmail, type, NotificationStatus.FAILED, maxAttempts, lastFailureReason);
    }

    private void saveRecord(
            UUID userId, String recipientEmail, NotificationType type, NotificationStatus status,
            int attempts, String failureReason) {
        notificationRecordRepository.save(
                new NotificationRecord(userId, recipientEmail, type, status, clock.instant(), attempts, failureReason));
    }

    private void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
