package com.example.hotelbooking.domain.exception;

/**
 * Guest details are missing or malformed (for example a blank name or an
 * email address without a valid shape).
 */
public final class InvalidGuestException extends DomainException {

    public InvalidGuestException(String message) {
        super(message);
    }
}
