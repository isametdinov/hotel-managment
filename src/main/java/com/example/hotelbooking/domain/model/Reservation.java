package com.example.hotelbooking.domain.model;

import com.example.hotelbooking.domain.enums.ReservationStatus;
import com.example.hotelbooking.domain.exception.ReservationAlreadyCancelledException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A booking of one room by one guest for one stay.
 * <p>
 * The entity is immutable: cancelling returns a new instance in the
 * {@link ReservationStatus#CANCELLED} state and records the cancellation instant.
 * There is no public status setter, so the only ways to reach CANCELLED are
 * {@link #cancel(Instant)} and persistence rehydration.
 */
public final class Reservation {

    private final ReservationId id;
    private final Guest guest;
    private final Room room;
    private final DateRange stay;
    private final ReservationStatus status;
    private final Instant createdAt;
    private final Instant cancelledAt;
    private final UUID userId;
    private final long totalPriceCents;

    private Reservation(ReservationId id,
                        Guest guest,
                        Room room,
                        DateRange stay,
                        ReservationStatus status,
                        Instant createdAt,
                        Instant cancelledAt,
                        UUID userId,
                        long totalPriceCents) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.guest = Objects.requireNonNull(guest, "guest must not be null");
        this.room = Objects.requireNonNull(room, "room must not be null");
        this.stay = Objects.requireNonNull(stay, "stay must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.cancelledAt = cancelledAt;
        this.userId = userId;
        if (totalPriceCents < 0) {
            throw new IllegalArgumentException("Reservation total cannot be negative.");
        }
        this.totalPriceCents = totalPriceCents;
        if (status == ReservationStatus.CANCELLED && cancelledAt == null) {
            throw new IllegalArgumentException("A cancelled reservation must record its cancellation instant.");
        }
        if (status == ReservationStatus.CONFIRMED && cancelledAt != null) {
            throw new IllegalArgumentException("A confirmed reservation cannot have a cancellation instant.");
        }
    }

    public static Reservation newConfirmed(Guest guest, Room room, DateRange stay, Instant createdAt) {
        return new Reservation(ReservationId.generate(), guest, room, stay,
            ReservationStatus.CONFIRMED, createdAt, null, null, 0);
        }

        public static Reservation newConfirmed(Guest guest, Room room, DateRange stay, Instant createdAt,
                           UUID userId, long totalPriceCents) {
        return new Reservation(ReservationId.generate(), guest, room, stay,
            ReservationStatus.CONFIRMED, createdAt, null, userId, totalPriceCents);
    }

    public static Reservation newConfirmed(ReservationId id,
                                           Guest guest,
                                           Room room,
                                           DateRange stay,
                                           Instant createdAt) {
        return new Reservation(id, guest, room, stay, ReservationStatus.CONFIRMED, createdAt, null,
            null, 0);
    }

    public static Reservation reconstitute(ReservationId id,
                                           Guest guest,
                                           Room room,
                                           DateRange stay,
                                           ReservationStatus status,
                                           Instant createdAt,
                                           Instant cancelledAt) {
        return new Reservation(id, guest, room, stay, status, createdAt, cancelledAt, null, 0);
    }

    public static Reservation reconstitute(ReservationId id, Guest guest, Room room, DateRange stay,
                                           ReservationStatus status, Instant createdAt, Instant cancelledAt,
                                           UUID userId, long totalPriceCents) {
        return new Reservation(id, guest, room, stay, status, createdAt, cancelledAt,
                userId, totalPriceCents);
    }

    /**
     * Returns a cancelled copy of this reservation.
     *
     * @throws ReservationAlreadyCancelledException when the reservation is already cancelled
     */
    public Reservation cancel(Instant cancelledAt) {
        Objects.requireNonNull(cancelledAt, "cancelledAt must not be null");
        if (status == ReservationStatus.CANCELLED) {
            throw new ReservationAlreadyCancelledException(id.value());
        }
        return new Reservation(id, guest, room, stay, ReservationStatus.CANCELLED, createdAt, cancelledAt,
            userId, totalPriceCents);
    }

    /**
     * Only confirmed reservations block room availability.
     */
    public boolean isBlocking() {
        return status.isBlocking();
    }

    public ReservationId id() {
        return id;
    }

    public Guest guest() {
        return guest;
    }

    public Room room() {
        return room;
    }

    public DateRange stay() {
        return stay;
    }

    public ReservationStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant cancelledAt() {
        return cancelledAt;
    }

    public UUID userId() {
        return userId;
    }

    public long totalPriceCents() {
        return totalPriceCents;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof Reservation reservation && id.equals(reservation.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Reservation[" + id.value() + ", " + room.number() + ", " + stay
                + ", " + status + "]";
    }
}
