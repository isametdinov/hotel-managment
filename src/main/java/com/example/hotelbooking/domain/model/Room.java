package com.example.hotelbooking.domain.model;

import com.example.hotelbooking.domain.enums.RoomType;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * A physical hotel room. Availability is date dependent and is therefore never stored
 * as a mutable property of the room; it is derived from confirmed reservations.
 */
public record Room(UUID id, String number, RoomType type, boolean active,
                   int floor, int capacity, long nightlyRateCents) {

    public Room {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(type, "type must not be null");
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Room number is required.");
        }
        if (floor < 1 || floor > 3 || capacity < 1 || nightlyRateCents < 0) {
            throw new IllegalArgumentException("Room floor, capacity or rate is invalid.");
        }
        number = number.trim().toUpperCase(Locale.ROOT);
    }

    public Room(UUID id, String number, RoomType type, boolean active) {
        this(id, number, type, active, 1, 1, 14500);
    }

    public boolean isActive() {
        return active;
    }

    public String displayName() {
        return number + " \u00b7 " + type.label() + " \u00b7 floor " + floor
            + " \u00b7 " + capacity + (capacity == 1 ? " guest" : " guests")
            + " \u00b7 $" + String.format(Locale.ROOT, "%.2f", nightlyRateCents / 100.0)
            + " / night" + (active ? "" : " (inactive)");
    }

    @Override
    public String toString() {
        return displayName();
    }
}
