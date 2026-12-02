package com.example.hotelbooking.domain.exception;

/**
 * Room data that cannot be accepted, for example an empty or malformed room number.
 */
public final class InvalidRoomException extends DomainException {

    public InvalidRoomException(String message) {
        super(message);
    }
}
