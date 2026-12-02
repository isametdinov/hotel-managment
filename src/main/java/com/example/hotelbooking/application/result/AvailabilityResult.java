package com.example.hotelbooking.application.result;

import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Room;

import java.util.List;
import java.util.Objects;

/**
 * Result of an availability search. It describes the searched stay together with
 * the rooms that are free for it at the moment of the search.
 */
public record AvailabilityResult(DateRange stay, List<Room> rooms) {

    public AvailabilityResult {
        Objects.requireNonNull(stay, "stay must not be null");
        rooms = List.copyOf(Objects.requireNonNull(rooms, "rooms must not be null"));
    }

    public boolean hasRooms() {
        return !rooms.isEmpty();
    }
}
