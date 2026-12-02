package com.example.hotelbooking.domain.enums;

/**
 * Lifecycle state of a reservation.
 * <p>
 * Only {@link #CONFIRMED} reservations block room availability. Cancelled rows are
 * retained for history and must never be deleted.
 */
public enum ReservationStatus {

    CONFIRMED("Confirmed"),
    CANCELLED("Cancelled");

    private final String label;

    ReservationStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean isBlocking() {
        return this == CONFIRMED;
    }

    public static ReservationStatus fromStorage(String stored) {
        return ReservationStatus.valueOf(stored);
    }
}
