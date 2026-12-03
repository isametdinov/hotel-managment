package com.example.hotelbooking.infrastructure;

import com.example.hotelbooking.application.result.BookingResult;
import com.example.hotelbooking.application.result.CancellationResult;
import com.example.hotelbooking.domain.enums.ReservationStatus;
import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.exception.DuplicateRoomNumberException;
import com.example.hotelbooking.domain.exception.ReservationNotFoundException;
import com.example.hotelbooking.domain.exception.RoomInactiveException;
import com.example.hotelbooking.domain.exception.RoomNotFoundException;
import com.example.hotelbooking.domain.exception.RoomUnavailableException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.ReservationId;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.infrastructure.persistence.migration.MigrationRunner;
import com.example.hotelbooking.infrastructure.persistence.migration.SqliteSchema;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteConnectionFactory;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteReservationRepository;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteRoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteRepositoryIntegrationTest {

    private static final LocalDate NOV_12 = LocalDate.of(2026, 11, 12);
    private static final LocalDate NOV_13 = LocalDate.of(2026, 11, 13);
    private static final LocalDate NOV_14 = LocalDate.of(2026, 11, 14);
    private static final LocalDate NOV_16 = LocalDate.of(2026, 11, 16);
    private static final Instant CREATED = Instant.parse("2026-11-01T09:00:00Z");
    private static final Instant CANCELLED = Instant.parse("2026-11-02T10:30:00Z");

    @TempDir
    Path tempDirectory;

    private SqliteConnectionFactory connectionFactory;
    private SqliteRoomRepository roomRepository;
    private SqliteReservationRepository reservationRepository;

    @BeforeEach
    void setUp() {
        connectionFactory = new SqliteConnectionFactory(
                tempDirectory.resolve("hotel-test.db"), 5_000);
        new MigrationRunner(connectionFactory).migrate();
        roomRepository = new SqliteRoomRepository(connectionFactory);
        reservationRepository = new SqliteReservationRepository(connectionFactory);
    }

    @Test
    void schemaIsCreatedAndSeedRoomsAreAvailable() {
        List<Room> rooms = roomRepository.findAll();

        assertEquals(36, rooms.size());
        assertEquals("101", rooms.get(0).number());
        assertEquals("312", rooms.get(35).number());
        assertEquals(RoomType.SINGLE, rooms.get(0).type());
        assertEquals(RoomType.LUXURY, rooms.get(1).type());
        assertTrue(rooms.stream().allMatch(Room::isActive));

        try (var connection = connectionFactory.open();
             var statement = connection.createStatement();
             var result = statement.executeQuery(
                     "SELECT category, COUNT(*) AS room_count FROM rooms GROUP BY category")) {
            var counts = new java.util.HashMap<String, Integer>();
            while (result.next()) {
                counts.put(result.getString("category"), result.getInt("room_count"));
            }
            assertEquals(7, counts.get("PRESIDENT_LUX"));
            assertEquals(10, counts.get("LUXURY"));
            assertEquals(9, counts.get("SINGLE"));
            assertEquals(10, counts.get("DUO"));
        } catch (java.sql.SQLException failure) {
            throw new AssertionError("Could not inspect seeded LaQue rooms.", failure);
        }
    }

    @Test
    void migrationsAreIdempotentAndRecordedInUserVersion() {
        MigrationRunner runner = new MigrationRunner(connectionFactory);

        assertEquals(0, runner.migrate(), "a second run must apply nothing");
        assertEquals(11, runner.currentVersion());
    }

        @Test
        void v9PreservesExistingReservationIdsAndKeepsHistoricalBookingsUnowned() {
        SqliteConnectionFactory oldFactory = new SqliteConnectionFactory(
            tempDirectory.resolve("hotel-v8.db"), 5_000);
        new MigrationRunner(oldFactory, SqliteSchema.migrations().subList(0, 8)).migrate();
        Guest guest = Guest.register("Maya Karimova", "maya@example.com");
        String oldReservationId = ReservationId.generate().value();
        try (Connection connection = oldFactory.open()) {
            try (PreparedStatement insertGuest = connection.prepareStatement(
                "INSERT INTO guests (id, name, email, phone, created_at) VALUES (?, ?, ?, NULL, ?)")) {
            insertGuest.setString(1, guest.id().toString());
            insertGuest.setString(2, guest.name());
            insertGuest.setString(3, guest.email());
            insertGuest.setString(4, CREATED.toString());
            insertGuest.executeUpdate();
            }
            try (PreparedStatement insertReservation = connection.prepareStatement(
                "INSERT INTO reservations (id, guest_id, room_id, check_in, check_out, status,"
                    + " created_at, cancelled_at) VALUES (?, ?, ?, ?, ?, 'CONFIRMED', ?, NULL)")) {
            insertReservation.setString(1, oldReservationId);
            insertReservation.setString(2, guest.id().toString());
            insertReservation.setString(3, SqliteSchema.STANDARD_ROOM_ID.toString());
            insertReservation.setString(4, NOV_12.toString());
            insertReservation.setString(5, NOV_14.toString());
            insertReservation.setString(6, CREATED.toString());
            insertReservation.executeUpdate();
            }
        } catch (SQLException failure) {
            throw new AssertionError("Could not prepare the legacy V8 reservation.", failure);
        }

        new MigrationRunner(oldFactory).migrate();
        Reservation afterUpgrade = new SqliteReservationRepository(oldFactory)
            .findById(new ReservationId(oldReservationId)).orElseThrow();

        assertEquals(oldReservationId, afterUpgrade.id().value());
        assertEquals(ReservationStatus.CONFIRMED, afterUpgrade.status());
        assertEquals(null, afterUpgrade.userId());
        assertEquals("101", afterUpgrade.room().number());
        assertEquals(29_000, afterUpgrade.totalPriceCents());
        }

    @Test
    void reopeningTheDatabasePreservesReservations() {
        BookingResult booking = bookStandardRoom();

        SqliteConnectionFactory reopenedFactory =
                new SqliteConnectionFactory(connectionFactory.databaseFile(), 5_000);
        Optional<Reservation> reloaded =
                new SqliteReservationRepository(reopenedFactory).findById(booking.reservationId());

        assertTrue(reloaded.isPresent());
        assertEquals(ReservationStatus.CONFIRMED, reloaded.orElseThrow().status());
        assertEquals("Maya Karimova", reloaded.orElseThrow().guest().name());
    }

    @Test
    void overlappingConfirmedReservationIsRejected() {
        bookStandardRoom();

        Guest omar = Guest.register("Omar Saidov", "omar@example.com");
        assertThrows(RoomUnavailableException.class,
                () -> reservationRepository.createReservationIfAvailable(
                        omar, SqliteSchema.STANDARD_ROOM_ID, new DateRange(NOV_13, NOV_16), CREATED));
        assertEquals(1, countConfirmedReservations());
    }

    @Test
    void adjacentStayIsAccepted() {
        bookStandardRoom();

        Guest nora = Guest.register("Nora Yusupova", "nora@example.com");
        BookingResult result = reservationRepository.createReservationIfAvailable(
                nora, SqliteSchema.STANDARD_ROOM_ID, new DateRange(NOV_14, NOV_16), CREATED);

        assertEquals(ReservationStatus.CONFIRMED, result.reservation().status());
        assertEquals(2, countConfirmedReservations());
    }

    @Test
    void availabilitySearchIgnoresCancelledReservations() {
        BookingResult booking = bookStandardRoom();
        List<String> beforeCancellation = availableRooms(NOV_12, NOV_14);
        assertEquals(35, beforeCancellation.size());
        assertFalse(beforeCancellation.contains("101"), "the booked room must be blocked");

        reservationRepository.cancel(booking.reservationId(), CANCELLED);

        List<String> afterCancellation = availableRooms(NOV_12, NOV_14);
        assertEquals(36, afterCancellation.size());
        assertTrue(afterCancellation.contains("101"));
    }

    @Test
    void cancellationKeepsTheReservationInHistory() {
        BookingResult booking = bookStandardRoom();

        CancellationResult result = reservationRepository.cancel(booking.reservationId(), CANCELLED);

        assertTrue(result instanceof CancellationResult.Cancelled);
        Reservation stored = reservationRepository.findById(booking.reservationId()).orElseThrow();
        assertEquals(ReservationStatus.CANCELLED, stored.status());
        assertEquals(CANCELLED, stored.cancelledAt());
    }

    @Test
    void cancellingTwiceReportsAlreadyCancelledWithoutChangingTheRecord() {
        BookingResult booking = bookStandardRoom();
        reservationRepository.cancel(booking.reservationId(), CANCELLED);
        Instant secondAttempt = Instant.parse("2026-11-03T11:00:00Z");

        CancellationResult result = reservationRepository.cancel(booking.reservationId(), secondAttempt);

        assertTrue(result instanceof CancellationResult.AlreadyCancelled);
        assertEquals(CANCELLED,
                reservationRepository.findById(booking.reservationId()).orElseThrow().cancelledAt());
    }

    @Test
    void cancellingUnknownReservationThrows() {
        ReservationId unknown = ReservationId.generate();
        assertThrows(ReservationNotFoundException.class,
                () -> reservationRepository.cancel(unknown, CANCELLED));
    }

    @Test
    void inactiveRoomCannotBeBooked() throws SQLException {
        executeRawUpdate("UPDATE rooms SET is_active = 0 WHERE id = ?",
                SqliteSchema.DELUXE_ROOM_ID.toString());

        Guest guest = Guest.register("Nora Yusupova", "nora@example.com");
        assertThrows(RoomInactiveException.class,
                () -> reservationRepository.createReservationIfAvailable(
                        guest, SqliteSchema.DELUXE_ROOM_ID, new DateRange(NOV_12, NOV_14), CREATED));
    }

    @Test
    void unknownRoomIsReportedAsNotFound() {
        Guest guest = Guest.register("Nora Yusupova", "nora@example.com");
        UUID missingRoom = UUID.randomUUID();

        assertThrows(RoomNotFoundException.class,
                () -> reservationRepository.createReservationIfAvailable(
                        guest, missingRoom, new DateRange(NOV_12, NOV_14), CREATED));
    }

    @Test
    void foreignKeysAreEnforced() {
        SQLException failure = assertThrows(SQLException.class, () -> executeRawUpdate(
                "INSERT INTO reservations"
                        + " (id, guest_id, room_id, check_in, check_out, status, created_at, cancelled_at)"
                        + " VALUES (?, ?, ?, ?, ?, 'CONFIRMED', ?, NULL)",
                "R-00000000000000000000000000000002",
                UUID.randomUUID().toString(),
                SqliteSchema.STANDARD_ROOM_ID.toString(),
                NOV_12.toString(),
                NOV_14.toString(),
                CREATED.toString()));

        assertTrue(failure.getMessage().toUpperCase(Locale.ROOT).contains("FOREIGN KEY"),
                "expected a foreign key failure, got: " + failure.getMessage());
    }

    @Test
    void dateCheckConstraintRejectsEmptyStay() throws SQLException {
        Guest guest = Guest.register("Maya Karimova", "maya@example.com");
        BookTheGuestOnly(guest);

        SQLException failure = assertThrows(SQLException.class, () -> executeRawUpdate(
                "INSERT INTO reservations"
                        + " (id, guest_id, room_id, check_in, check_out, status, created_at, cancelled_at)"
                        + " VALUES (?, ?, ?, ?, ?, 'CONFIRMED', ?, NULL)",
                "R-00000000000000000000000000000003",
                guest.id().toString(),
                SqliteSchema.STANDARD_ROOM_ID.toString(),
                NOV_12.toString(),
                NOV_12.toString(),
                CREATED.toString()));

        assertTrue(failure.getMessage().toUpperCase(Locale.ROOT).contains("CHECK"),
                "expected a check constraint failure, got: " + failure.getMessage());
    }

    @Test
    void overlapTriggerGuardsDirectWrites() {
        BookingResult booking = bookStandardRoom();

        SQLException failure = assertThrows(SQLException.class, () -> executeRawUpdate(
                "INSERT INTO reservations"
                        + " (id, guest_id, room_id, check_in, check_out, status, created_at, cancelled_at)"
                        + " VALUES (?, ?, ?, ?, ?, 'CONFIRMED', ?, NULL)",
                "R-00000000000000000000000000000004",
                booking.reservation().guest().id().toString(),
                SqliteSchema.STANDARD_ROOM_ID.toString(),
                NOV_13.toString(),
                NOV_16.toString(),
                CREATED.toString()));

        assertTrue(failure.getMessage().toLowerCase(Locale.ROOT).contains("room_unavailable"),
                "expected the overlap trigger message, got: " + failure.getMessage());
        assertEquals(1, countAllReservations());
    }

    @Test
    void preparedStatementsStoreGuestTextVerbatim() {
        String suspiciousName = "Maya'); DROP TABLE reservations;--";
        Guest guest = Guest.register(suspiciousName, "maya+drop@example.com");

        BookingResult booking = reservationRepository.createReservationIfAvailable(
                guest, SqliteSchema.STANDARD_ROOM_ID, new DateRange(NOV_12, NOV_14), CREATED);

        assertEquals(1, countAllReservations(), "the reservations table must still exist");
        Reservation stored = reservationRepository.findById(booking.reservationId()).orElseThrow();
        assertEquals(suspiciousName, stored.guest().name());
        assertEquals("maya+drop@example.com", stored.guest().email());
    }

    @Test
    void availabilitySearchListsActiveRoomsOnly() throws SQLException {
        executeRawUpdate("UPDATE rooms SET is_active = 0 WHERE id = ?",
                SqliteSchema.DELUXE_ROOM_ID.toString());

        List<String> activeRooms = availableRooms(NOV_12, NOV_14);
        assertEquals(35, activeRooms.size());
        assertFalse(activeRooms.contains("102"));
    }

    @Test
    void addedRoomIsPersistedAndListedInNumberOrder() {
        Room added = roomRepository.add(new Room(UUID.randomUUID(), "R9", RoomType.DELUXE, true));

        assertEquals("R9", added.number());
        List<Room> listed = roomRepository.findAll();
        assertEquals(37, listed.size());
        assertEquals("101", listed.get(0).number());
        assertEquals("R9", listed.get(listed.size() - 1).number());
        assertEquals(RoomType.DELUXE,
                roomRepository.findById(added.id()).orElseThrow().type());
    }

    @Test
    void duplicateRoomNumberIsRejectedByTheUniqueConstraint() {
        assertThrows(DuplicateRoomNumberException.class,
            () -> roomRepository.add(new Room(UUID.randomUUID(), "101", RoomType.STANDARD, true)));
        assertEquals(36, roomRepository.findAll().size());
    }

    @Test
    void deactivatingARoomPersistsAndRemovesItFromAvailability() {
        Room r7 = roomRepository.findById(SqliteSchema.STANDARD_ROOM_ID).orElseThrow();

        roomRepository.update(new Room(r7.id(), r7.number(), r7.type(), false,
            r7.floor(), r7.capacity(), r7.nightlyRateCents()));

        assertFalse(roomRepository.findById(SqliteSchema.STANDARD_ROOM_ID).orElseThrow().isActive());
        List<String> activeRooms = availableRooms(NOV_12, NOV_14);
        assertEquals(35, activeRooms.size());
        assertFalse(activeRooms.contains("101"));
        assertEquals(36, roomRepository.findAll().size(), "the room must stay in the list");
    }

    @Test
    void updatingAnUnknownRoomIsReportedAsNotFound() {
        assertThrows(RoomNotFoundException.class,
                () -> roomRepository.update(
                        new Room(UUID.randomUUID(), "R9", RoomType.STANDARD, true)));
    }

    private BookingResult bookStandardRoom() {
        Guest maya = Guest.register("Maya Karimova", "maya@example.com");
        return reservationRepository.createReservationIfAvailable(
                maya, SqliteSchema.STANDARD_ROOM_ID, new DateRange(NOV_12, NOV_14), CREATED);
    }

    private void BookTheGuestOnly(Guest guest) throws SQLException {
        executeRawUpdate("INSERT OR IGNORE INTO guests (id, name, email, phone, created_at)"
                        + " VALUES (?, ?, ?, NULL, ?)",
                guest.id().toString(), guest.name(), guest.email(), CREATED.toString());
    }

    private List<String> availableRooms(LocalDate checkIn, LocalDate checkOut) {
        return roomRepository.findAvailableRooms(new DateRange(checkIn, checkOut)).stream()
                .map(Room::number)
                .toList();
    }

    private void executeRawUpdate(String sql, String... parameters) throws SQLException {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < parameters.length; index++) {
                statement.setString(index + 1, parameters[index]);
            }
            statement.executeUpdate();
        }
    }

    private long countConfirmedReservations() {
        return count("SELECT COUNT(*) FROM reservations WHERE status = 'CONFIRMED'");
    }

    private long countAllReservations() {
        return count("SELECT COUNT(*) FROM reservations");
    }

    private long count(String sql) {
        try (Connection connection = connectionFactory.open();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            assertNotNull(resultSet);
            assertTrue(resultSet.next());
            return resultSet.getLong(1);
        } catch (SQLException failure) {
            throw new AssertionError("Count query failed: " + sql, failure);
        }
    }
}
