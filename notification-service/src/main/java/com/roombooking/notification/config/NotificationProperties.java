package com.roombooking.notification.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "notification")
public record NotificationProperties(Mail mail, Retry retry, String timezone, Kafka kafka) {

    public record Mail(String fromAddress) {
    }

    public record Retry(int maxAttempts, Duration initialBackoff) {
    }

    public record Kafka(String userEventsTopic, String bookingEventsTopic) {
    }
}
