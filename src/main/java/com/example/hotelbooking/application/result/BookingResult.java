package com.example.hotelbooking.application.result;

import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.ReservationId;

import java.util.Objects;

/**
 * Successful booking outcome: the reservation that was committed.
 */
public record BookingResult(Reservation reservation) {

    public BookingResult {
        Objects.requireNonNull(reservation, "reservation must not be null");
    }

    public ReservationId reservationId() {
        return reservation.id();
    }
}
