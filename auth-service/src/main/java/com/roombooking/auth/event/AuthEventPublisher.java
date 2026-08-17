package com.roombooking.auth.event;

import com.roombooking.auth.domain.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class AuthEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public AuthEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
    }

    public void publishUserRegistered(User user) {
        applicationEventPublisher.publishEvent(new UserRegisteredApplicationEvent(user));
    }
}
