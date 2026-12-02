package com.example.hotelbooking.domain.exception;

/**
 * No reservation exists for the supplied identifier.
 */
public final class ReservationNotFoundException extends DomainException {

    private final String reservationId;

    public ReservationNotFoundException(String reservationId) {
        super("Reservation " + reservationId + " was not found.");
        this.reservationId = reservationId;
    }

    public String reservationId() {
        return reservationId;
    }
}
