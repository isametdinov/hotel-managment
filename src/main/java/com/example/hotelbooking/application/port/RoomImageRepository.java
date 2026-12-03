package com.example.hotelbooking.application.port;

import com.example.hotelbooking.domain.enums.RoomType;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

/**
 * Manual room photography managed from the administrator console.
 * <p>
 * A photograph belongs to a room class, not to a single room: the administrator
 * uploads one picture for Single, one for Duo, one for Lux and one for President Lux,
 * and every room of that class shows it.
 */
public interface RoomImageRepository {

    /** Room classes that already have a usable photo file. */
    Map<RoomType, Path> imagesByType();

    Optional<Path> imageFor(RoomType type);

    /**
     * Stores a copy of the chosen image for the room class and replaces the previous one.
     *
     * @throws IllegalArgumentException when the file is missing or not a supported image
     */
    Path store(RoomType type, Path source);
}
