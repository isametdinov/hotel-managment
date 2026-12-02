package com.example.hotelbooking.application.port;

import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Room;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Access to rooms. Implementations live in the infrastructure layer.
 */
public interface RoomRepository {

    List<Room> findAll();

    List<Room> findActiveRooms();

    Optional<Room> findById(UUID roomId);

    /**
     * Rooms that are active and have no confirmed reservation overlapping the stay.
     * The result is informational: the booking operation re-checks availability
     * inside its protected transaction.
     */
    List<Room> findAvailableRooms(DateRange stay);

    /**
     * Stores a new room.
     *
     * @throws com.example.hotelbooking.domain.exception.DuplicateRoomNumberException
     *         when the number is already used by another room
     */
    Room add(Room room);

    /**
     * Updates number, type and active state of an existing room.
     *
     * @throws com.example.hotelbooking.domain.exception.RoomNotFoundException
     *         when the room no longer exists
     * @throws com.example.hotelbooking.domain.exception.DuplicateRoomNumberException
     *         when the new number is already used by another room
     */
    Room update(Room room);
}
