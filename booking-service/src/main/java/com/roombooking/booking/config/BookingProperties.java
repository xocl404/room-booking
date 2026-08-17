package com.roombooking.booking.config;

import java.time.LocalTime;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "booking")
public record BookingProperties(
        int slotGranularityMinutes,
        int minDurationMinutes,
        int maxDurationHours,
        int maxAdvanceDays,
        int maxActiveBookingsPerUser,
        int cancellationCutoffMinutes,
        int maxAvailabilityPeriodDays,
        WorkingHours workingHours,
        String timezone,
        Kafka kafka,
        Reminder reminder) {

    public record WorkingHours(LocalTime start, LocalTime end) {
    }

    public record Kafka(String bookingEventsTopic) {
    }

    public record Reminder(int windowMinutes, long scanIntervalMs) {
    }
}
