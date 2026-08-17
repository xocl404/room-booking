package com.roombooking.events.user;

import java.time.Instant;
import java.util.UUID;

public record UserRegistered(UUID eventId, Instant occurredAt, UUID userId, String email, String name) {
}
