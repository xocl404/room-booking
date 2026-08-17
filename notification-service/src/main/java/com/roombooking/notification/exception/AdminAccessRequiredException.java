package com.roombooking.notification.exception;

import org.springframework.http.HttpStatus;

public class AdminAccessRequiredException extends DomainException {

    public AdminAccessRequiredException() {
        super(HttpStatus.FORBIDDEN, "ADMIN_ACCESS_REQUIRED", "This action requires ADMIN role");
    }
}
