package com.roombooking.notification.event;

import com.roombooking.events.user.UserRegistered;
import com.roombooking.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@KafkaListener(topics = "${notification.kafka.user-events-topic}")
public class UserEventListener {

    private static final Logger log = LoggerFactory.getLogger(UserEventListener.class);

    private final NotificationService notificationService;

    public UserEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaHandler
    public void onUserRegistered(UserRegistered event) {
        notificationService.handleUserRegistered(event);
    }

    @KafkaHandler(isDefault = true)
    public void onUnknownEvent(Object event) {
        log.warn("Unrecognized user event type: {}", event.getClass());
    }
}
