package com.roombooking.auth.event;

import com.roombooking.auth.config.AuthProperties;
import com.roombooking.auth.domain.User;
import com.roombooking.events.user.UserRegistered;
import java.time.Clock;
import java.util.UUID;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AuthKafkaEventListener {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final AuthProperties authProperties;
    private final Clock clock;

    public AuthKafkaEventListener(
            KafkaTemplate<String, Object> kafkaTemplate, AuthProperties authProperties, Clock clock) {
        this.kafkaTemplate = kafkaTemplate;
        this.authProperties = authProperties;
        this.clock = clock;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserRegistered(UserRegisteredApplicationEvent event) {
        User user = event.user();
        UserRegistered payload = new UserRegistered(
                UUID.randomUUID(), clock.instant(), user.getId(), user.getEmail(), user.getName());
        kafkaTemplate.send(authProperties.kafka().userEventsTopic(), user.getId().toString(), payload);
    }
}
