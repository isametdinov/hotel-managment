package com.example.hotelbooking.infrastructure;

import com.example.hotelbooking.application.result.BookingResult;
import com.example.hotelbooking.application.result.CancellationResult;
import com.example.hotelbooking.domain.exception.PersistenceException;
import com.example.hotelbooking.domain.exception.RoomUnavailableException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.ReservationId;
import com.example.hotelbooking.infrastructure.persistence.migration.MigrationRunner;
import com.example.hotelbooking.infrastructure.persistence.migration.SqliteSchema;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteConnectionFactory;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that two threads on separate connections cannot create overlapping
 * confirmed reservations for the same room.
 */
class ConcurrentBookingIntegrationTest {

    private static final LocalDate NOV_12 = LocalDate.of(2026, 11, 12);
    private static final LocalDate NOV_13 = LocalDate.of(2026, 11, 13);
    private static final LocalDate NOV_14 = LocalDate.of(2026, 11, 14);
    private static final LocalDate NOV_15 = LocalDate.of(2026, 11, 15);
    private static final LocalDate NOV_16 = LocalDate.of(2026, 11, 16);

    @TempDir
    Path tempDirectory;

    private SqliteConnectionFactory connectionFactory;

    @BeforeEach
    void setUp() {
        connectionFactory = new SqliteConnectionFactory(
                tempDirectory.resolve("concurrent-test.db"), 5_000);
        new MigrationRunner(connectionFactory).migrate();
    }

    @Test
    @Timeout(60)
    void onlyOneOfTwoIdenticalConcurrentBookingsIsConfirmed() throws Exception {
        Attempts attempts = attemptConcurrently(NOV_12, NOV_14, NOV_12, NOV_14);

        assertEquals(1, attempts.successes.size(), "exactly one booking must be confirmed");
        assertEquals(1, attempts.failures.size());
        assertHandledConflict(attempts.failures.get(0));
        assertEquals(1, countConfirmed(SqliteSchema.STANDARD_ROOM_ID));
        assertNoOverlappingConfirmedRows();
    }

    @Test
    @Timeout(60)
    void partiallyOverlappingConcurrentBookingsConflict() throws Exception {
        Attempts attempts = attemptConcurrently(NOV_12, NOV_15, NOV_13, NOV_16);

        assertEquals(1, attempts.successes.size());
        assertEquals(1, attempts.failures.size());
        assertHandledConflict(attempts.failures.get(0));
        assertEquals(1, countConfirmed(SqliteSchema.STANDARD_ROOM_ID));
        assertNoOverlappingConfirmedRows();
    }

    @Test
    @Timeout(60)
    void adjacentStaysAreBothAcceptedUnderContention() throws Exception {
        Attempts attempts = attemptConcurrently(NOV_12, NOV_14, NOV_14, NOV_16);

        assertEquals(2, attempts.successes.size(), "adjacent stays must not conflict");
        assertTrue(attempts.failures.isEmpty());
        assertEquals(2, countConfirmed(SqliteSchema.STANDARD_ROOM_ID));
        assertNoOverlappingConfirmedRows();
    }

    @Test
    @Timeout(60)
    void aCancelledBookingNoLongerBlocksTheDates() throws Exception {
        SqliteReservationRepository repository = new SqliteReservationRepository(connectionFactory);
        BookingResult first = repository.createReservationIfAvailable(
                Guest.register("Maya Karimova", "maya@example.com"),
                SqliteSchema.STANDARD_ROOM_ID,
                new DateRange(NOV_12, NOV_14),
                Instant.now());

        CancellationResult cancelled = repository.cancel(first.reservationId(), Instant.now());

        assertInstanceOf(CancellationResult.Cancelled.class, cancelled);

        Attempts attempts = attemptConcurrently(NOV_12, NOV_14);
        assertEquals(1, attempts.successes.size(), "released dates must be bookable again");
        assertEquals(1, countConfirmed(SqliteSchema.STANDARD_ROOM_ID));
        assertNoOverlappingConfirmedRows();
    }

    private void assertHandledConflict(Throwable failure) {
        assertTrue(failure instanceof RoomUnavailableException
                        || failure instanceof PersistenceException,
                "expected an unavailable result or a handled busy failure, got: " + failure);
    }

    private Attempts attemptConcurrently(Object... stayPairs) throws Exception {
        List<DateRange> stays = new ArrayList<>();
        for (int index = 0; index < stayPairs.length; index += 2) {
            LocalDate checkIn = (LocalDate) stayPairs[index];
            LocalDate checkOut = (LocalDate) stayPairs[index + 1];
            stays.add(new DateRange(checkIn, checkOut));
        }

        int attemptCount = stays.size();
        CyclicBarrier startLatch = new CyclicBarrier(attemptCount);
        ExecutorService pool = Executors.newFixedThreadPool(attemptCount);

        try {
            List<Future<BookingResult>> futures = new ArrayList<>();
            for (int index = 0; index < attemptCount; index++) {
                DateRange stay = stays.get(index);
                int guestNumber = index;
                SqliteReservationRepository repository =
                        new SqliteReservationRepository(connectionFactory);
                futures.add(pool.submit(() -> {
                    startLatch.await(10, TimeUnit.SECONDS);
                    return repository.createReservationIfAvailable(
                            Guest.register("Guest " + guestNumber,
                                    "guest" + guestNumber + "@example.com"),
                            SqliteSchema.STANDARD_ROOM_ID,
                            stay,
                            Instant.now());
                }));
            }

            List<BookingResult> successes = new ArrayList<>();
            List<Throwable> failures = new ArrayList<>();
            for (Future<BookingResult> future : futures) {
                try {
                    successes.add(future.get(30, TimeUnit.SECONDS));
                } catch (ExecutionException failure) {
                    failures.add(failure.getCause());
                }
            }
            return new Attempts(successes, failures);
        } finally {
            pool.shutdownNow();
        }
    }

    private long countConfirmed(java.util.UUID roomId) {
        String sql = "SELECT COUNT(*) FROM reservations"
                + " WHERE room_id = ? AND status = 'CONFIRMED'";
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, roomId.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                return resultSet.getLong(1);
            }
        } catch (SQLException failure) {
            throw new AssertionError("Counting confirmed reservations failed.", failure);
        }
    }

    /**
     * Asserts that no pair of confirmed reservations for one room overlaps, which
     * is the invariant the whole booking strategy exists to guarantee.
     */
    private void assertNoOverlappingConfirmedRows() {
        String sql = "SELECT COUNT(*) FROM reservations a"
                + " JOIN reservations b"
                + "   ON a.room_id = b.room_id AND a.id < b.id"
                + " WHERE a.status = 'CONFIRMED' AND b.status = 'CONFIRMED'"
                + "   AND a.check_in < b.check_out AND b.check_in < a.check_out";
        try (Connection connection = connectionFactory.open();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue(resultSet.next());
            assertEquals(0, resultSet.getLong(1), "overlapping confirmed reservations exist");
        } catch (SQLException failure) {
            throw new AssertionError("Overlap check failed.", failure);
        }
    }

    private record Attempts(List<BookingResult> successes, List<Throwable> failures) {
    }
}
