package com.example.hotelbooking.application.service;

import com.example.hotelbooking.application.port.NotificationSender;
import com.example.hotelbooking.application.port.ReservationRepository;
import com.example.hotelbooking.application.port.RoomRepository;
import com.example.hotelbooking.application.result.AvailabilityResult;
import com.example.hotelbooking.application.result.BookingResult;
import com.example.hotelbooking.application.result.CancellationResult;
import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.exception.InvalidRoomException;
import com.example.hotelbooking.domain.exception.ReservationNotFoundException;
import com.example.hotelbooking.domain.exception.RoomNotFoundException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.ReservationId;
import com.example.hotelbooking.domain.model.Room;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Application service coordinating the booking use cases.
 * <p>
 * It validates use-case input, delegates the authoritative availability decision to
 * the repository transaction, returns typed results and sends a local confirmation
 * only after a booking has been committed. It contains no SQL and no JavaFX code.
 */
public final class BookingService {

    private static final Logger LOG = LoggerFactory.getLogger(BookingService.class);

    /** Room numbers are short codes such as R7 or 204; they are stored upper case. */
    private static final Pattern ROOM_NUMBER_PATTERN = Pattern.compile("^[A-Z0-9][A-Z0-9-]{0,9}$");

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final NotificationSender notificationSender;
    private final Clock clock;

    public BookingService(ReservationRepository reservationRepository,
                          RoomRepository roomRepository,
                          NotificationSender notificationSender,
                          Clock clock) {
        this.reservationRepository = Objects.requireNonNull(reservationRepository, "reservationRepository");
        this.roomRepository = Objects.requireNonNull(roomRepository, "roomRepository");
        this.notificationSender = Objects.requireNonNull(notificationSender, "notificationSender");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public List<Room> listRooms() {
        return roomRepository.findAll();
    }

    /** Every reservation in the hotel, newest first. Reserved for the administrator console. */
    public List<Reservation> listAllReservations() {
        return reservationRepository.findAll();
    }

    /**
     * Registers a new room in service. The number is trimmed and stored upper case so
     * that "r7" and "R7" are the same room.
     */
    public Room addRoom(String number, RoomType type) {
        Objects.requireNonNull(type, "type must not be null");
        Room room = new Room(UUID.randomUUID(), validRoomNumber(number), type, true);
        Room stored = roomRepository.add(room);
        LOG.info("Room {} ({}) added.", stored.number(), stored.type());
        return stored;
    }

    /**
     * Changes the category of an existing room. Existing reservations keep the room they
     * were booked for; the new category only affects future bookings.
     */
    public Room changeRoomType(UUID roomId, RoomType type) {
        Objects.requireNonNull(roomId, "roomId must not be null");
        Objects.requireNonNull(type, "type must not be null");
        Room room = loadRoom(roomId);
        return roomRepository.update(new Room(room.id(), room.number(), type, room.isActive(),
            room.floor(), room.capacity(), room.nightlyRateCents()));
    }

    /**
     * Takes a room out of service, or puts it back. Deactivating never touches existing
     * reservations: confirmed stays are still honoured, but no new booking is accepted.
     */
    public Room setRoomActive(UUID roomId, boolean active) {
        Objects.requireNonNull(roomId, "roomId must not be null");
        Room room = loadRoom(roomId);
        Room updated = roomRepository.update(
            new Room(room.id(), room.number(), room.type(), active,
                room.floor(), room.capacity(), room.nightlyRateCents()));
        LOG.info("Room {} is now {}.", updated.number(), active ? "active" : "inactive");
        return updated;
    }

    private Room loadRoom(UUID roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));
    }

    private static String validRoomNumber(String number) {
        String normalized = number == null ? "" : number.trim().toUpperCase(Locale.ROOT);
        if (!ROOM_NUMBER_PATTERN.matcher(normalized).matches()) {
            throw new InvalidRoomException(
                    "Enter a room number of 1 to 10 letters, digits or dashes, for example R7.");
        }
        return normalized;
    }

    public AvailabilityResult findFreeRooms(DateRange stay) {
        Objects.requireNonNull(stay, "stay must not be null");
        return new AvailabilityResult(stay, roomRepository.findAvailableRooms(stay));
    }

    public BookingResult reserve(Guest guest, UUID roomId, DateRange stay) {
        Objects.requireNonNull(guest, "guest must not be null");
        Objects.requireNonNull(roomId, "roomId must not be null");
        Objects.requireNonNull(stay, "stay must not be null");

        Instant createdAt = clock.instant();
        BookingResult result = reservationRepository.createReservationIfAvailable(guest, roomId, stay, createdAt);

        try {
            notificationSender.sendBookingConfirmation(result.reservation());
        } catch (RuntimeException notificationFailure) {
            // The booking is already committed; a local confirmation problem must not
            // turn a successful reservation into an error for reception staff.
            LOG.warn("Booking confirmation could not be delivered for reservation {}.",
                    result.reservationId().value(), notificationFailure);
        }
        return result;
    }

    public CancellationResult cancel(String reservationId) {
        ReservationId id = ReservationId.tryParse(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(String.valueOf(reservationId)));
        return reservationRepository.cancel(id, clock.instant());
    }

    /**
     * Returns empty for unknown and for malformed identifiers, so the lookup screen
     * can simply say that no such reservation exists.
     */
    public Optional<Reservation> findReservation(String reservationId) {
        return ReservationId.tryParse(reservationId)
                .flatMap(reservationRepository::findById);
    }
}
