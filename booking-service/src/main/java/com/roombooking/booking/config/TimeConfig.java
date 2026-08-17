package com.roombooking.booking.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {

    private final BookingProperties bookingProperties;

    public TimeConfig(BookingProperties bookingProperties) {
        this.bookingProperties = bookingProperties;
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ZoneId workspaceZoneId() {
        return ZoneId.of(bookingProperties.timezone());
    }
}
