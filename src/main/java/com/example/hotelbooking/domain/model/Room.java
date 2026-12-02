package com.example.hotelbooking.domain.model;

import com.example.hotelbooking.domain.enums.RoomType;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * A physical hotel room. Availability is date dependent and is therefore never stored
 * as a mutable property of the room; it is derived from confirmed reservations.
 */
public record Room(UUID id, String number, RoomType type, boolean active) {

    public Room {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(type, "type must not be null");
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Room number is required.");
        }
        number = number.trim().toUpperCase(Locale.ROOT);
    }

    public boolean isActive() {
        return active;
    }

    public String displayName() {
        return number + " \u2014 " + type.label() + (active ? "" : " (inactive)");
    }

    @Override
    public String toString() {
        return displayName();
    }
}
