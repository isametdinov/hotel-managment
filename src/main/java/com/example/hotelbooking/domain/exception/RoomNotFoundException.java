package com.example.hotelbooking.domain.exception;

import java.util.UUID;

/**
 * No room exists for the supplied identifier.
 */
public final class RoomNotFoundException extends DomainException {

    private final UUID roomId;

    public RoomNotFoundException(UUID roomId) {
        super("Room " + roomId + " was not found.");
        this.roomId = roomId;
    }

    public UUID roomId() {
        return roomId;
    }
}
