package com.roombooking.auth.exception;

import org.springframework.http.HttpStatus;

public class PasswordTooLongException extends DomainException {

    public PasswordTooLongException(int maxBytes) {
        super(HttpStatus.BAD_REQUEST, "PASSWORD_TOO_LONG", "Password must not exceed " + maxBytes + " bytes");
    }
}
