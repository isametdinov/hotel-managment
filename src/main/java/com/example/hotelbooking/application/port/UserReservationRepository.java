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

/** Persistence contract for account-owned reservations. All lookups and mutations are owner-scoped. */
public interface UserReservationRepository {

    BookingResult createForUser(Guest guest, UUID roomId, DateRange stay, Instant createdAt, UUID userId);

    List<Reservation> findAllForUser(UUID userId);

    Optional<Reservation> findByIdForUser(ReservationId reservationId, UUID userId);

    CancellationResult cancelForUser(ReservationId reservationId, Instant cancelledAt, UUID userId);
}
