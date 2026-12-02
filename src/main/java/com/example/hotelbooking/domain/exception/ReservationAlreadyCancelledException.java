package com.example.hotelbooking.domain.exception;

/**
 * A reservation that is already cancelled was cancelled again in the domain model.
 * The application layer reports this as the explicit
 * {@code CancellationResult.AlreadyCancelled} outcome instead of failing the request.
 */
public final class ReservationAlreadyCancelledException extends DomainException {

    public ReservationAlreadyCancelledException(String reservationId) {
        super("Reservation " + reservationId + " is already cancelled.");
    }
}
