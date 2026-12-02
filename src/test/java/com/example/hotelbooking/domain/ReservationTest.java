package com.example.hotelbooking.domain;

import com.example.hotelbooking.domain.enums.ReservationStatus;
import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.exception.ReservationAlreadyCancelledException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.ReservationId;
import com.example.hotelbooking.domain.model.Room;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationTest {

    private static final Instant CREATED = Instant.parse("2026-11-01T09:00:00Z");
    private static final Instant CANCELLED = Instant.parse("2026-11-02T10:30:00Z");
    private static final Guest GUEST = Guest.register("Maya Karimova", "maya@example.com");
    private static final Room ROOM = new Room(UUID.randomUUID(), "R7", RoomType.STANDARD, true);
    private static final DateRange STAY = new DateRange(
            LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 14));

    @Test
    void aNewReservationIsConfirmedAndBlocking() {
        Reservation reservation = Reservation.newConfirmed(GUEST, ROOM, STAY, CREATED);

        assertEquals(ReservationStatus.CONFIRMED, reservation.status());
        assertTrue(reservation.isBlocking());
        assertEquals(CREATED, reservation.createdAt());
        assertNull(reservation.cancelledAt());
    }

    @Test
    void cancellationChangesStatusAndRecordsTheInstant() {
        Reservation cancelled = Reservation.newConfirmed(GUEST, ROOM, STAY, CREATED).cancel(CANCELLED);

        assertEquals(ReservationStatus.CANCELLED, cancelled.status());
        assertEquals(CANCELLED, cancelled.cancelledAt());
        assertFalse(cancelled.isBlocking());
    }

    @Test
    void cancellationDoesNotMutateTheOriginalInstance() {
        Reservation confirmed = Reservation.newConfirmed(GUEST, ROOM, STAY, CREATED);
        Reservation cancelled = confirmed.cancel(CANCELLED);

        assertEquals(ReservationStatus.CONFIRMED, confirmed.status());
        assertNull(confirmed.cancelledAt());
        assertEquals(confirmed.id(), cancelled.id());
    }

    @Test
    void repeatedCancellationIsRejectedInTheDomainModel() {
        Reservation cancelled = Reservation.newConfirmed(GUEST, ROOM, STAY, CREATED).cancel(CANCELLED);
        assertThrows(ReservationAlreadyCancelledException.class, () -> cancelled.cancel(CANCELLED));
    }

    @Test
    void generatedIdentifiersAreReadableAndDoNotCollide() {
        Set<String> ids = new HashSet<>();
        for (int index = 0; index < 500; index++) {
            Reservation reservation = Reservation.newConfirmed(GUEST, ROOM, STAY, CREATED);
            String id = reservation.id().value();
            assertTrue(id.matches("R-[0-9A-F]{32}"), "unexpected identifier shape: " + id);
            assertTrue(ids.add(id), "duplicate identifier generated: " + id);
        }
    }

    @Test
    void identifierParsingAcceptsStoredValuesAndRejectsNoise() {
        ReservationId id = ReservationId.generate();
        assertEquals(id, ReservationId.tryParse(id.value()).orElseThrow());
        assertTrue(ReservationId.tryParse("R-123").isEmpty());
        assertTrue(ReservationId.tryParse(null).isEmpty());
    }

    @Test
    void reconstitutedCancelledReservationKeepsItsHistory() {
        ReservationId id = ReservationId.generate();
        Reservation restored = Reservation.reconstitute(id, GUEST, ROOM, STAY,
                ReservationStatus.CANCELLED, CREATED, CANCELLED);

        assertEquals(id, restored.id());
        assertNotNull(restored.cancelledAt());
        assertFalse(restored.isBlocking());
    }
}
