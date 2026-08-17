package com.roombooking.auth.event;

import com.roombooking.auth.domain.User;

public record UserRegisteredApplicationEvent(User user) {
}
