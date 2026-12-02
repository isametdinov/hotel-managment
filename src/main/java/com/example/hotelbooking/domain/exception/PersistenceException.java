package com.example.hotelbooking.domain.exception;

/**
 * Technical database failure that callers cannot act on beyond retrying later.
 * <p>
 * SQL text, file paths and driver messages stay in the log; the presentation layer
 * shows a generic message. The cause is retained for diagnostics.
 */
public final class PersistenceException extends DomainException {

    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
