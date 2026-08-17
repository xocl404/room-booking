package com.roombooking.booking.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    private final BookingProperties bookingProperties;

    public KafkaTopicConfig(BookingProperties bookingProperties) {
        this.bookingProperties = bookingProperties;
    }

    @Bean
    public NewTopic bookingEventsTopic() {
        return TopicBuilder.name(bookingProperties.kafka().bookingEventsTopic())
                .partitions(3)
                .replicas(1)
                .build();
    }
}
