package com.example.hotelbooking.domain.exception;

/**
 * Base type for every expected business failure in the application.
 * <p>
 * Domain and application failures are unchecked so that use cases keep clean signatures,
 * while the presentation layer maps them into reception-friendly messages. Unexpected
 * technical failures use {@link PersistenceException} instead of leaking SQL details.
 */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
