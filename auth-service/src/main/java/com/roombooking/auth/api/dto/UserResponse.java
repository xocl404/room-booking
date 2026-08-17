package com.roombooking.auth.api.dto;

import com.roombooking.auth.domain.Role;
import java.util.Set;
import java.util.UUID;

public record UserResponse(UUID id, String email, String name, Set<Role> roles) {
}
