package com.roombooking.notification.service;

import com.roombooking.notification.api.dto.NotificationResponse;
import com.roombooking.notification.domain.NotificationRecord;

final class NotificationMapper {

    private NotificationMapper() {
    }

    static NotificationResponse toResponse(NotificationRecord record) {
        return new NotificationResponse(
                record.getId(),
                record.getUserId(),
                record.getRecipientEmail(),
                record.getType(),
                record.getStatus(),
                record.getOccurredAt(),
                record.getAttempts(),
                record.getFailureReason());
    }
}
