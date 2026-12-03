package com.example.hotelbooking.infrastructure.persistence.sqlite;

import com.example.hotelbooking.application.port.ReservationRepository;
import com.example.hotelbooking.application.port.UserReservationRepository;
import com.example.hotelbooking.application.result.BookingResult;
import com.example.hotelbooking.application.result.CancellationResult;
import com.example.hotelbooking.domain.exception.ReservationNotFoundException;
import com.example.hotelbooking.domain.exception.RoomInactiveException;
import com.example.hotelbooking.domain.exception.RoomNotFoundException;
import com.example.hotelbooking.domain.exception.RoomUnavailableException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.ReservationId;
import com.example.hotelbooking.domain.model.Room;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * SQLite implementation of the reservation port.
 * <p>
 * Booking correctness depends on one property of this class: availability is checked
 * and the row is inserted inside the same {@code BEGIN IMMEDIATE} transaction. The
 * immediate transaction acquires SQLite's single writer lock before the check, so a
 * competing booking on another connection waits and then sees the committed row.
 */
public final class SqliteReservationRepository implements ReservationRepository, UserReservationRepository {

    private static final Logger LOG = LoggerFactory.getLogger(SqliteReservationRepository.class);

    private static final String RESERVATION_SELECT =
            "SELECT res.id AS reservation_id,"
                    + " res.check_in, res.check_out, res.status, res.created_at, res.cancelled_at,"
                    + " res.user_id, res.total_price_cents,"
                    + " g.id AS guest_id, g.name AS guest_name, g.email AS guest_email,"
                    + " g.phone AS guest_phone,"
                    + " r.id AS room_id, r.number AS room_number, r.type AS room_type,"
                    + " r.is_active AS room_active, r.category AS room_category,"
                    + " r.floor AS room_floor, r.capacity AS room_capacity,"
                    + " r.nightly_rate_cents AS room_nightly_rate_cents"
                    + " FROM reservations res"
                    + " JOIN guests g ON g.id = res.guest_id"
                    + " JOIN rooms r ON r.id = res.room_id";

    private static final String OVERLAP_LOOKUP =
            "SELECT 1 FROM reservations existing"
                    + " WHERE existing.room_id = ?"
                    + "   AND existing.status = 'CONFIRMED'"
                    + "   AND existing.check_in < ?"
                    + "   AND ? < existing.check_out"
                    + " LIMIT 1";

    private final SqliteConnectionFactory connectionFactory;

    public SqliteReservationRepository(SqliteConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory, "connectionFactory");
    }

    @Override
    public BookingResult createReservationIfAvailable(Guest guest,
                                                       UUID roomId,
                                                       DateRange stay,
                                                       Instant createdAt) {
        Objects.requireNonNull(guest, "guest must not be null");
        Objects.requireNonNull(roomId, "roomId must not be null");
        Objects.requireNonNull(stay, "stay must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");

        return SqliteRetry.execute("Creating the reservation",
            () -> createInImmediateTransaction(guest, roomId, stay, createdAt, null));
    }

        @Override
        public BookingResult createForUser(Guest guest, UUID roomId, DateRange stay,
                           Instant createdAt, UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return SqliteRetry.execute("Creating the reservation",
            () -> createInImmediateTransaction(guest, roomId, stay, createdAt, userId));
        }

    @Override
    public Optional<Reservation> findById(ReservationId reservationId) {
        Objects.requireNonNull(reservationId, "reservationId must not be null");
        return SqliteRetry.execute("Loading the reservation", () -> {
            try (Connection connection = connectionFactory.open()) {
                return findById(connection, reservationId);
            }
        });
    }

    @Override
    public List<Reservation> findAll() {
        return SqliteRetry.execute("Loading reservations", () -> {
            try (Connection connection = connectionFactory.open();
                 PreparedStatement statement = connection.prepareStatement(
                         RESERVATION_SELECT + " ORDER BY res.created_at DESC");
                 ResultSet resultSet = statement.executeQuery()) {
                List<Reservation> reservations = new ArrayList<>();
                while (resultSet.next()) {
                    reservations.add(SqliteRows.mapReservation(resultSet));
                }
                return List.copyOf(reservations);
            }
        });
    }

    @Override
    public List<Reservation> findAllForUser(UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return SqliteRetry.execute("Loading user reservations", () -> {
            try (Connection connection = connectionFactory.open();
                 PreparedStatement statement = connection.prepareStatement(
                         RESERVATION_SELECT + " WHERE res.user_id = ? ORDER BY res.created_at DESC")) {
                statement.setString(1, userId.toString());
                try (ResultSet resultSet = statement.executeQuery()) {
                    List<Reservation> reservations = new ArrayList<>();
                    while (resultSet.next()) {
                        reservations.add(SqliteRows.mapReservation(resultSet));
                    }
                    return List.copyOf(reservations);
                }
            }
        });
    }

    @Override
    public Optional<Reservation> findByIdForUser(ReservationId reservationId, UUID userId) {
        Objects.requireNonNull(reservationId, "reservationId must not be null");
        Objects.requireNonNull(userId, "userId must not be null");
        return SqliteRetry.execute("Loading user reservation", () -> {
            try (Connection connection = connectionFactory.open();
                 PreparedStatement statement = connection.prepareStatement(
                         RESERVATION_SELECT + " WHERE res.id = ? AND res.user_id = ?")) {
                statement.setString(1, reservationId.value());
                statement.setString(2, userId.toString());
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(SqliteRows.mapReservation(resultSet))
                            : Optional.empty();
                }
            }
        });
    }

    @Override
    public CancellationResult cancel(ReservationId reservationId, Instant cancelledAt) {
        Objects.requireNonNull(reservationId, "reservationId must not be null");
        Objects.requireNonNull(cancelledAt, "cancelledAt must not be null");
        return SqliteRetry.execute("Cancelling the reservation",
                () -> cancelInImmediateTransaction(reservationId, cancelledAt, null));
    }

    @Override
    public CancellationResult cancelForUser(ReservationId reservationId, Instant cancelledAt, UUID userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        return SqliteRetry.execute("Cancelling the reservation",
                () -> cancelInImmediateTransaction(reservationId, cancelledAt, userId));
    }

    private BookingResult createInImmediateTransaction(Guest guest,
                                                        UUID roomId,
                                                        DateRange stay,
                                                        Instant createdAt,
                                                        UUID userId) throws SQLException {
        try (Connection connection = connectionFactory.open()) {
            beginImmediate(connection);
            boolean committed = false;
            try {
                Room room = loadRoom(connection, roomId);
                if (hasConfirmedOverlap(connection, roomId, stay)) {
                    throw new RoomUnavailableException(roomId, room.number(), stay);
                }

                storeGuest(connection, guest, createdAt);
                long totalPriceCents = Math.multiplyExact(room.nightlyRateCents(),
                    ChronoUnit.DAYS.between(stay.checkIn(), stay.checkOut()));
                Reservation reservation = Reservation.newConfirmed(
                    guest, room, stay, createdAt, userId, totalPriceCents);
                insertReservation(connection, reservation);

                commit(connection);
                committed = true;
                return new BookingResult(reservation);
            } finally {
                if (!committed) {
                    rollbackQuietly(connection);
                }
            }
        }
    }

    private CancellationResult cancelInImmediateTransaction(ReservationId reservationId,
                                                             Instant cancelledAt,
                                                             UUID userId) throws SQLException {
        try (Connection connection = connectionFactory.open()) {
            beginImmediate(connection);
            boolean committed = false;
            try {
                Optional<Reservation> existing = userId == null
                    ? findById(connection, reservationId)
                    : findByIdForUser(connection, reservationId, userId);
                if (existing.isEmpty()) {
                    throw new ReservationNotFoundException(reservationId.value());
                }

                if (!existing.get().isBlocking()) {
                    commit(connection);
                    committed = true;
                    return new CancellationResult.AlreadyCancelled(reservationId);
                }

                int updated;
                String updateSql = "UPDATE reservations SET status = 'CANCELLED', cancelled_at = ?"
                        + " WHERE id = ? AND status = 'CONFIRMED'"
                        + (userId == null ? "" : " AND user_id = ?");
                try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                    statement.setString(1, cancelledAt.toString());
                    statement.setString(2, reservationId.value());
                    if (userId != null) {
                        statement.setString(3, userId.toString());
                    }
                    updated = statement.executeUpdate();
                }

                commit(connection);
                committed = true;
                return updated == 0
                        ? new CancellationResult.AlreadyCancelled(reservationId)
                        : new CancellationResult.Cancelled(reservationId, cancelledAt);
            } finally {
                if (!committed) {
                    rollbackQuietly(connection);
                }
            }
        }
    }

    private Room loadRoom(Connection connection, UUID roomId) throws SQLException {
        Room room = SqliteRoomRepository.findRoom(connection, roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));
        if (!room.isActive()) {
            throw new RoomInactiveException(room.id(), room.number());
        }
        return room;
    }

    private boolean hasConfirmedOverlap(Connection connection, UUID roomId, DateRange stay)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(OVERLAP_LOOKUP)) {
            statement.setString(1, roomId.toString());
            statement.setString(2, stay.checkOut().toString());
            statement.setString(3, stay.checkIn().toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private void storeGuest(Connection connection, Guest guest, Instant createdAt) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO guests (id, name, email, phone, created_at)"
                        + " VALUES (?, ?, ?, ?, ?)"
                        + " ON CONFLICT(id) DO UPDATE SET"
                        + " name = excluded.name, email = excluded.email, phone = excluded.phone")) {
            statement.setString(1, guest.id().toString());
            statement.setString(2, guest.name());
            statement.setString(3, guest.email());
            statement.setString(4, guest.phone());
            statement.setString(5, createdAt.toString());
            statement.executeUpdate();
        }
    }

    private void insertReservation(Connection connection, Reservation reservation) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO reservations"
                + " (id, guest_id, room_id, check_in, check_out, status, created_at, cancelled_at,"
                + " user_id, total_price_cents) VALUES (?, ?, ?, ?, ?, ?, ?, NULL, ?, ?)")) {
            statement.setString(1, reservation.id().value());
            statement.setString(2, reservation.guest().id().toString());
            statement.setString(3, reservation.room().id().toString());
            statement.setString(4, reservation.stay().checkIn().toString());
            statement.setString(5, reservation.stay().checkOut().toString());
            statement.setString(6, reservation.status().name());
            statement.setString(7, reservation.createdAt().toString());
            statement.setString(8, reservation.userId() == null ? null : reservation.userId().toString());
            statement.setLong(9, reservation.totalPriceCents());
            statement.executeUpdate();
        } catch (SQLException failure) {
            if (SqliteErrors.isOverlapTriggerAbort(failure)) {
                throw new RoomUnavailableException(
                        reservation.room().id(), reservation.room().number(), reservation.stay());
            }
            throw failure;
        }
    }

    private Optional<Reservation> findById(Connection connection, ReservationId reservationId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                RESERVATION_SELECT + " WHERE res.id = ?")) {
            statement.setString(1, reservationId.value());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(SqliteRows.mapReservation(resultSet))
                        : Optional.empty();
            }
        }
    }

    private Optional<Reservation> findByIdForUser(Connection connection, ReservationId reservationId,
                                                   UUID userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                RESERVATION_SELECT + " WHERE res.id = ? AND res.user_id = ?")) {
            statement.setString(1, reservationId.value());
            statement.setString(2, userId.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(SqliteRows.mapReservation(resultSet))
                        : Optional.empty();
            }
        }
    }

    private static void beginImmediate(Connection connection) throws SQLException {
        executeControl(connection, "BEGIN IMMEDIATE");
    }

    private static void commit(Connection connection) throws SQLException {
        executeControl(connection, "COMMIT");
    }

    private static void rollbackQuietly(Connection connection) {
        try {
            executeControl(connection, "ROLLBACK");
        } catch (SQLException rollbackFailure) {
            // Never mask the original failure with a rollback problem: the connection
            // is closed right after this, and SQLite discards an open transaction.
            LOG.warn("Rolling back the booking transaction did not succeed.", rollbackFailure);
        }
    }

    private static void executeControl(Connection connection, String statementText)
            throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(statementText);
        }
    }
}
