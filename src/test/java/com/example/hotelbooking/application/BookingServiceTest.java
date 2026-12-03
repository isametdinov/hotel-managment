package com.example.hotelbooking.application;

import com.example.hotelbooking.application.port.NotificationSender;
import com.example.hotelbooking.application.port.ReservationRepository;
import com.example.hotelbooking.application.port.RoomRepository;
import com.example.hotelbooking.application.result.BookingResult;
import com.example.hotelbooking.application.result.CancellationResult;
import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.domain.enums.ReservationStatus;
import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.exception.DuplicateRoomNumberException;
import com.example.hotelbooking.domain.exception.InvalidRoomException;
import com.example.hotelbooking.domain.exception.ReservationNotFoundException;
import com.example.hotelbooking.domain.exception.RoomNotFoundException;
import com.example.hotelbooking.domain.exception.RoomUnavailableException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.ReservationId;
import com.example.hotelbooking.domain.model.Room;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingServiceTest {

    private static final LocalDate NOV_12 = LocalDate.of(2026, 11, 12);
    private static final LocalDate NOV_13 = LocalDate.of(2026, 11, 13);
    private static final LocalDate NOV_14 = LocalDate.of(2026, 11, 14);
    private static final LocalDate NOV_16 = LocalDate.of(2026, 11, 16);
    private static final Instant NOW = Instant.parse("2026-11-01T09:00:00Z");
    private static final UUID ROOM_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Room R7 = new Room(ROOM_ID, "R7", RoomType.STANDARD, true);

    private InMemoryReservationRepository reservationRepository;
    private RecordingNotificationSender notifications;
    private BookingService service;
    private Guest maya;

    @BeforeEach
    void setUp() {
        reservationRepository = new InMemoryReservationRepository();
        InMemoryRoomRepository roomRepository =
                new InMemoryRoomRepository(List.of(R7), reservationRepository);
        notifications = new RecordingNotificationSender();
        service = new BookingService(reservationRepository, roomRepository, notifications,
                Clock.fixed(NOW, ZoneOffset.UTC));
        maya = Guest.register("Maya Karimova", "maya@example.com");
    }

    @Test
    void roomListContainsRegisteredRooms() {
        assertEquals(1, service.listRooms().size());
        assertEquals("R7", service.listRooms().get(0).number());
    }

    @Test
    void freeRoomSearchReturnsActiveRooms() {
        assertEquals(List.of(R7), service.findFreeRooms(new DateRange(NOV_12, NOV_14)).rooms());
    }

    @Test
    void freeRoomSearchExcludesOverlappingConfirmedBooking() {
        service.reserve(maya, ROOM_ID, new DateRange(NOV_12, NOV_14));

        assertTrue(service.findFreeRooms(new DateRange(NOV_13, NOV_16)).rooms().isEmpty());
    }

    @Test
    void successfulBookingReturnsReservationIdAndSendsConfirmation() {
        BookingResult result = service.reserve(maya, ROOM_ID, new DateRange(NOV_12, NOV_14));

        assertNotNull(result.reservationId());
        assertEquals(ReservationStatus.CONFIRMED, result.reservation().status());
        assertEquals(1, notifications.sent.size());
        assertEquals(result.reservationId(), notifications.sent.get(0).id());
    }

    @Test
    void overlappingBookingIsRejected() {
        service.reserve(maya, ROOM_ID, new DateRange(NOV_12, NOV_14));

        Guest omar = Guest.register("Omar Saidov", "omar@example.com");
        assertThrows(RoomUnavailableException.class,
                () -> service.reserve(omar, ROOM_ID, new DateRange(NOV_13, NOV_16)));
        assertEquals(1, notifications.sent.size());
    }

    @Test
    void adjacentBookingIsAccepted() {
        service.reserve(maya, ROOM_ID, new DateRange(NOV_12, NOV_14));

        Guest nora = Guest.register("Nora Yusupova", "nora@example.com");
        BookingResult result = service.reserve(nora, ROOM_ID, new DateRange(NOV_14, NOV_16));

        assertEquals(ReservationStatus.CONFIRMED, result.reservation().status());
        assertEquals(2, notifications.sent.size());
    }

    @Test
    void notificationFailureDoesNotFailACommittedBooking() {
        notifications.failureToThrow = new IllegalStateException("local notification unavailable");

        BookingResult result = assertDoesNotThrow(
                () -> service.reserve(maya, ROOM_ID, new DateRange(NOV_12, NOV_14)));

        assertEquals(ReservationStatus.CONFIRMED, result.reservation().status());
        assertTrue(reservationRepository.findById(result.reservationId()).isPresent());
    }

    @Test
    void cancellationReleasesTheDatesAndKeepsTheRecord() {
        BookingResult booking = service.reserve(maya, ROOM_ID, new DateRange(NOV_12, NOV_14));

        CancellationResult result = service.cancel(booking.reservationId().value());

        assertInstanceOf(CancellationResult.Cancelled.class, result);
        Reservation stored = service.findReservation(booking.reservationId().value()).orElseThrow();
        assertEquals(ReservationStatus.CANCELLED, stored.status());
        assertNotNull(stored.cancelledAt());
        assertEquals(List.of(R7), service.findFreeRooms(new DateRange(NOV_12, NOV_14)).rooms());
    }

    @Test
    void repeatedCancellationReportsAlreadyCancelled() {
        BookingResult booking = service.reserve(maya, ROOM_ID, new DateRange(NOV_12, NOV_14));
        service.cancel(booking.reservationId().value());

        CancellationResult second = service.cancel(booking.reservationId().value());

        assertInstanceOf(CancellationResult.AlreadyCancelled.class, second);
    }

    @Test
    void cancellingUnknownReservationIsReportedAsNotFound() {
        assertThrows(ReservationNotFoundException.class,
                () -> service.cancel("R-00000000000000000000000000000000"));
        assertThrows(ReservationNotFoundException.class, () -> service.cancel("not-an-id"));
    }

    @Test
    void lookupReturnsEmptyForUnknownOrMalformedIdentifier() {
        assertTrue(service.findReservation("R-00000000000000000000000000000000").isEmpty());
        assertTrue(service.findReservation("not-an-id").isEmpty());
        assertTrue(service.findReservation(null).isEmpty());
    }

    @Test
    void addedRoomIsStoredAsActiveWithANormalizedNumber() {
        Room room = service.addRoom("  r9 ", RoomType.DELUXE);

        assertEquals("R9", room.number());
        assertEquals(RoomType.DELUXE, room.type());
        assertTrue(room.isActive());
        assertEquals(2, service.listRooms().size());
    }

    @Test
    void malformedRoomNumberIsRejected() {
        assertThrows(InvalidRoomException.class, () -> service.addRoom("   ", RoomType.STANDARD));
        assertThrows(InvalidRoomException.class, () -> service.addRoom("R7!", RoomType.STANDARD));
        assertThrows(InvalidRoomException.class, () -> service.addRoom(null, RoomType.STANDARD));
        assertEquals(1, service.listRooms().size());
    }

    @Test
    void duplicateRoomNumberIsRejected() {
        assertThrows(DuplicateRoomNumberException.class,
                () -> service.addRoom("r7", RoomType.STANDARD));
        assertEquals(1, service.listRooms().size());
    }

    @Test
    void changingRoomCategoryUpdatesTheRoom() {
        Room updated = service.changeRoomType(ROOM_ID, RoomType.DELUXE);

        assertEquals(RoomType.DELUXE, updated.type());
        assertEquals(RoomType.DELUXE, service.listRooms().get(0).type());
    }

    @Test
    void deactivatedRoomLeavesAvailabilityButStaysInTheList() {
        service.setRoomActive(ROOM_ID, false);

        assertTrue(service.findFreeRooms(new DateRange(NOV_12, NOV_14)).rooms().isEmpty());
        assertEquals(1, service.listRooms().size());
        assertFalse(service.listRooms().get(0).isActive());
    }

    @Test
    void updatingAnUnknownRoomIsReportedAsNotFound() {
        assertThrows(RoomNotFoundException.class,
                () -> service.setRoomActive(UUID.randomUUID(), false));
    }

    @Test
    void bookingRejectsMissingInput() {
        assertThrows(NullPointerException.class,
                () -> service.reserve(null, ROOM_ID, new DateRange(NOV_12, NOV_14)));
        assertThrows(NullPointerException.class,
                () -> service.reserve(maya, null, new DateRange(NOV_12, NOV_14)));
        assertThrows(NullPointerException.class,
                () -> service.reserve(maya, ROOM_ID, null));
    }

    private static final class InMemoryRoomRepository implements RoomRepository {

        private final List<Room> rooms;
        private final InMemoryReservationRepository reservationRepository;

        private InMemoryRoomRepository(List<Room> rooms,
                                       InMemoryReservationRepository reservationRepository) {
            this.rooms = new ArrayList<>(rooms);
            this.reservationRepository = reservationRepository;
        }

        @Override
        public Room add(Room room) {
            boolean numberTaken = rooms.stream()
                    .anyMatch(existing -> existing.number().equals(room.number()));
            if (numberTaken) {
                throw new DuplicateRoomNumberException(room.number());
            }
            rooms.add(room);
            return room;
        }

        @Override
        public Room update(Room room) {
            for (int index = 0; index < rooms.size(); index++) {
                if (rooms.get(index).id().equals(room.id())) {
                    rooms.set(index, room);
                    return room;
                }
            }
            throw new RoomNotFoundException(room.id());
        }

        @Override
        public List<Room> findAll() {
            return rooms;
        }

        @Override
        public List<Room> findActiveRooms() {
            return rooms.stream().filter(Room::isActive).toList();
        }

        @Override
        public Optional<Room> findById(UUID roomId) {
            return rooms.stream().filter(room -> room.id().equals(roomId)).findFirst();
        }

        @Override
        public List<Room> findAvailableRooms(DateRange stay) {
            return rooms.stream()
                    .filter(Room::isActive)
                    .filter(room -> reservationRepository.blockingFor(room.id()).stream()
                            .noneMatch(reservation -> reservation.stay().overlaps(stay)))
                    .toList();
        }
    }

    private static final class InMemoryReservationRepository implements ReservationRepository {

        private final Map<String, Reservation> byId = new LinkedHashMap<>();

        private List<Reservation> blockingFor(UUID roomId) {
            return byId.values().stream()
                    .filter(Reservation::isBlocking)
                    .filter(reservation -> reservation.room().id().equals(roomId))
                    .toList();
        }

        @Override
        public BookingResult createReservationIfAvailable(Guest guest,
                                                            UUID roomId,
                                                            DateRange stay,
                                                            Instant createdAt) {
            boolean conflict = blockingFor(roomId).stream()
                    .anyMatch(reservation -> reservation.stay().overlaps(stay));
            if (conflict) {
                throw new RoomUnavailableException(roomId, R7.number(), stay);
            }
            Reservation reservation = Reservation.newConfirmed(guest, R7, stay, createdAt);
            byId.put(reservation.id().value(), reservation);
            return new BookingResult(reservation);
        }

        @Override
        public Optional<Reservation> findById(ReservationId reservationId) {
            return Optional.ofNullable(byId.get(reservationId.value()));
        }

        @Override
        public List<Reservation> findAll() {
            return byId.values().stream()
                    .sorted(Comparator.comparing(Reservation::createdAt).reversed())
                    .toList();
        }

        @Override
        public CancellationResult cancel(ReservationId reservationId, Instant cancelledAt) {
            Reservation existing = byId.get(reservationId.value());
            if (existing == null) {
                throw new ReservationNotFoundException(reservationId.value());
            }
            if (!existing.isBlocking()) {
                return new CancellationResult.AlreadyCancelled(reservationId);
            }
            byId.put(reservationId.value(), existing.cancel(cancelledAt));
            return new CancellationResult.Cancelled(reservationId, cancelledAt);
        }
    }

    private static final class RecordingNotificationSender implements NotificationSender {

        private final List<Reservation> sent = new ArrayList<>();
        private RuntimeException failureToThrow;

        @Override
        public void sendBookingConfirmation(Reservation reservation) {
            if (failureToThrow != null) {
                throw failureToThrow;
            }
            sent.add(reservation);
        }
    }
}
