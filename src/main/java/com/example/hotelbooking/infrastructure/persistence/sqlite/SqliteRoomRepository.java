package com.example.hotelbooking.infrastructure.persistence.sqlite;

import com.example.hotelbooking.application.port.RoomRepository;
import com.example.hotelbooking.domain.exception.DuplicateRoomNumberException;
import com.example.hotelbooking.domain.exception.RoomNotFoundException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Room;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * SQLite implementation of {@link RoomRepository}. All SQL of the application for
 * room data lives here.
 */
public final class SqliteRoomRepository implements RoomRepository {

    private static final String SELECT_BASE =
            "SELECT id, number, type, is_active, category, floor, capacity, nightly_rate_cents FROM rooms ";

    private final SqliteConnectionFactory connectionFactory;

    public SqliteRoomRepository(SqliteConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory, "connectionFactory");
    }

    @Override
    public List<Room> findAll() {
        return queryRooms(SELECT_BASE + "ORDER BY number", null, null);
    }

    @Override
    public List<Room> findActiveRooms() {
        return queryRooms(SELECT_BASE + "WHERE is_active = 1 ORDER BY number", null, null);
    }

    @Override
    public Optional<Room> findById(UUID roomId) {
        Objects.requireNonNull(roomId, "roomId must not be null");
        List<Room> rooms = queryRooms(SELECT_BASE + "WHERE id = ?", roomId.toString(), null);
        return rooms.stream().findFirst();
    }

    @Override
    public List<Room> findAvailableRooms(DateRange stay) {
        Objects.requireNonNull(stay, "stay must not be null");
        String sql = SELECT_BASE
                + "WHERE is_active = 1 AND NOT EXISTS ("
                + "  SELECT 1 FROM reservations existing"
                + "  WHERE existing.room_id = rooms.id"
                + "    AND existing.status = 'CONFIRMED'"
                + "    AND existing.check_in < ?"
                + "    AND ? < existing.check_out"
                + ") ORDER BY number";
        return queryRooms(sql, stay.checkOut().toString(), stay.checkIn().toString());
    }

    @Override
    public Room add(Room room) {
        Objects.requireNonNull(room, "room must not be null");
        return SqliteRetry.execute("Adding the room", () -> {
            try (Connection connection = connectionFactory.open();
                 PreparedStatement statement = connection.prepareStatement(
                         "INSERT INTO rooms (id, number, type, is_active, category, floor, capacity, nightly_rate_cents)"
                             + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                statement.setString(1, room.id().toString());
                statement.setString(2, room.number());
                statement.setString(3, legacyType(room.type()));
                statement.setInt(4, room.isActive() ? 1 : 0);
                statement.setString(5, room.type().name());
                statement.setInt(6, room.floor());
                statement.setInt(7, room.capacity());
                statement.setLong(8, room.nightlyRateCents());
                statement.executeUpdate();
                return room;
            } catch (SQLException failure) {
                if (SqliteErrors.isUniqueViolation(failure)) {
                    throw new DuplicateRoomNumberException(room.number());
                }
                throw failure;
            }
        });
    }

    @Override
    public Room update(Room room) {
        Objects.requireNonNull(room, "room must not be null");
        return SqliteRetry.execute("Updating the room", () -> {
            int updated;
            try (Connection connection = connectionFactory.open();
                 PreparedStatement statement = connection.prepareStatement(
                         "UPDATE rooms SET number = ?, type = ?, is_active = ?, category = ?, floor = ?,"
                             + " capacity = ?, nightly_rate_cents = ? WHERE id = ?")) {
                statement.setString(1, room.number());
                    statement.setString(2, legacyType(room.type()));
                statement.setInt(3, room.isActive() ? 1 : 0);
                    statement.setString(4, room.type().name());
                    statement.setInt(5, room.floor());
                    statement.setInt(6, room.capacity());
                    statement.setLong(7, room.nightlyRateCents());
                    statement.setString(8, room.id().toString());
                updated = statement.executeUpdate();
            } catch (SQLException failure) {
                if (SqliteErrors.isUniqueViolation(failure)) {
                    throw new DuplicateRoomNumberException(room.number());
                }
                throw failure;
            }
            if (updated == 0) {
                throw new RoomNotFoundException(room.id());
            }
            return room;
        });
    }

    private List<Room> queryRooms(String sql, String firstParameter, String secondParameter) {
        return SqliteRetry.execute("Loading rooms", () -> {
            try (Connection connection = connectionFactory.open();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                if (firstParameter != null) {
                    statement.setString(1, firstParameter);
                }
                if (secondParameter != null) {
                    statement.setString(2, secondParameter);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    List<Room> rooms = new ArrayList<>();
                    while (resultSet.next()) {
                        rooms.add(SqliteRows.mapRoom(resultSet));
                    }
                    return List.copyOf(rooms);
                }
            }
        });
    }

    /**
     * Reads one room inside an existing transaction (used by the booking transaction).
     */
    static Optional<Room> findRoom(Connection connection, UUID roomId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, number, type, is_active, category, floor, capacity, nightly_rate_cents"
                    + " FROM rooms WHERE id = ?")) {
            statement.setString(1, roomId.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(SqliteRows.mapRoom(resultSet)) : Optional.empty();
            }
        }
    }

    private static String legacyType(com.example.hotelbooking.domain.enums.RoomType type) {
        return switch (type) {
            case SINGLE, DUO, STANDARD -> "STANDARD";
            case DELUXE, LUXURY, PRESIDENT_LUX -> "DELUXE";
        };
    }
}
