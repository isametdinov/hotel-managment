package com.example.hotelbooking.domain.exception;

import java.util.UUID;

/**
 * The room exists but is retired from service, so it cannot be newly reserved.
 */
public final class RoomInactiveException extends DomainException {

    private final UUID roomId;

    public RoomInactiveException(UUID roomId, String roomNumber) {
        super("Room " + roomNumber + " is currently inactive and cannot be booked.");
        this.roomId = roomId;
    }

    public UUID roomId() {
        return roomId;
    }
}
