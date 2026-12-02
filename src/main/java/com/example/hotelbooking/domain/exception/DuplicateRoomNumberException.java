package com.example.hotelbooking.domain.exception;

/**
 * A room with this number already exists. Room numbers identify a physical room,
 * so two rooms in one hotel can never share a number.
 */
public final class DuplicateRoomNumberException extends DomainException {

    private final String roomNumber;

    public DuplicateRoomNumberException(String roomNumber) {
        super("Room " + roomNumber + " already exists. Choose a different room number.");
        this.roomNumber = roomNumber;
    }

    public String roomNumber() {
        return roomNumber;
    }
}
