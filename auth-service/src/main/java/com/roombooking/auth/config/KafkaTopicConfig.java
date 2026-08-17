package com.roombooking.auth.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    private final AuthProperties authProperties;

    public KafkaTopicConfig(AuthProperties authProperties) {
        this.authProperties = authProperties;
    }

    @Bean
    public NewTopic userEventsTopic() {
        return TopicBuilder.name(authProperties.kafka().userEventsTopic())
                .partitions(3)
                .replicas(1)
                .build();
    }
}
