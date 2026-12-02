package com.example.hotelbooking.domain.exception;

/**
 * The requested stay is not a valid half-open interval, usually because the
 * check-out date is not after the check-in date.
 */
public final class InvalidDateRangeException extends DomainException {

    public InvalidDateRangeException(String message) {
        super(message);
    }
}
