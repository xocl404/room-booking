package com.roombooking.notification.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {

    private final NotificationProperties notificationProperties;

    public TimeConfig(NotificationProperties notificationProperties) {
        this.notificationProperties = notificationProperties;
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ZoneId displayZoneId() {
        return ZoneId.of(notificationProperties.timezone());
    }
}
