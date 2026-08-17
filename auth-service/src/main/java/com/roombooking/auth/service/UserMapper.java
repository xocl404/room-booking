package com.roombooking.auth.service;

import com.roombooking.auth.api.dto.UserResponse;
import com.roombooking.auth.domain.User;

final class UserMapper {

    private UserMapper() {
    }

    static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getName(), user.getRoles());
    }
}
