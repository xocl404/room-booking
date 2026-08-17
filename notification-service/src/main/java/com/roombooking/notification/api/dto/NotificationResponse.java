package com.roombooking.notification.api.dto;

import com.roombooking.notification.domain.NotificationStatus;
import com.roombooking.notification.domain.NotificationType;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID userId,
        String recipientEmail,
        NotificationType type,
        NotificationStatus status,
        Instant occurredAt,
        int attempts,
        String failureReason) {
}
