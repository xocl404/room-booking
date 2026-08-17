package com.roombooking.notification.api;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public record CurrentUserRoles(Set<String> roles) {

    private static final String ADMIN = "ADMIN";

    public static CurrentUserRoles parse(String header) {
        if (header == null || header.isBlank()) {
            return new CurrentUserRoles(Set.of());
        }
        Set<String> parsedRoles = Arrays.stream(header.split(","))
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        return new CurrentUserRoles(parsedRoles);
    }

    public boolean isAdmin() {
        return roles.contains(ADMIN);
    }
}
