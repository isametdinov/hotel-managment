package com.example.hotelbooking.application.port;

import com.example.hotelbooking.application.result.BookingResult;
import com.example.hotelbooking.application.result.CancellationResult;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.ReservationId;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence contract for reservations.
 * <p>
 * {@link #createReservationIfAvailable} owns conflict checking and insertion in a
 * single serialized database transaction. There is deliberately no public
 * "check then save" pair, so no caller can bypass the safety guarantee.
 */
public interface ReservationRepository {

    BookingResult createReservationIfAvailable(Guest guest, UUID roomId, DateRange stay, Instant createdAt);

    Optional<Reservation> findById(ReservationId reservationId);

    /** Every reservation, newest first. Used by the administrator console only. */
    List<Reservation> findAll();

    CancellationResult cancel(ReservationId reservationId, Instant cancelledAt);
}
