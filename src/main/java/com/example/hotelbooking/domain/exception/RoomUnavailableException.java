package com.example.hotelbooking.domain.exception;

import com.example.hotelbooking.domain.model.DateRange;

import java.util.UUID;

/**
 * The room already holds a confirmed reservation that overlaps the requested stay.
 * <p>
 * This is the authoritative answer produced inside the booking transaction, not the
 * result of an earlier availability search.
 */
public final class RoomUnavailableException extends DomainException {

    private final UUID roomId;
    private final String roomNumber;
    private final DateRange stay;

    public RoomUnavailableException(UUID roomId, String roomNumber, DateRange stay) {
        super("Room " + roomNumber + " is not available from " + stay.checkIn()
                + " to " + stay.checkOut() + ".");
        this.roomId = roomId;
        this.roomNumber = roomNumber;
        this.stay = stay;
    }

    public UUID roomId() {
        return roomId;
    }

    public String roomNumber() {
        return roomNumber;
    }

    public DateRange stay() {
        return stay;
    }
}
