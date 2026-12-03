package com.example.hotelbooking.application.service;

import com.example.hotelbooking.application.port.NotificationSender;
import com.example.hotelbooking.application.port.UserReservationRepository;
import com.example.hotelbooking.application.result.BookingResult;
import com.example.hotelbooking.application.result.CancellationResult;
import com.example.hotelbooking.domain.exception.ReservationNotFoundException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.ReservationId;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Personal reservation use cases scoped to the current account in every query and mutation. */
public final class UserReservationService {

    private final UserReservationRepository reservations;
    private final NotificationSender notifications;
    private final SessionManager session;
    private final Clock clock;

    public UserReservationService(UserReservationRepository reservations, NotificationSender notifications,
                                  SessionManager session, Clock clock) {
        this.reservations = Objects.requireNonNull(reservations, "reservations must not be null");
        this.notifications = Objects.requireNonNull(notifications, "notifications must not be null");
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public BookingResult reserve(Guest guest, UUID roomId, DateRange stay) {
        var user = session.requireUser();
        BookingResult result = reservations.createForUser(guest, roomId, stay, clock.instant(), user.id());
        try {
            notifications.sendBookingConfirmation(result.reservation());
        } catch (RuntimeException ignored) {
            // Booking persistence has committed; a local notification cannot reverse it.
        }
        return result;
    }

    public List<Reservation> myReservations() {
        return reservations.findAllForUser(session.requireUser().id());
    }

    public Optional<Reservation> findMyReservation(String reservationId) {
        var id = ReservationId.tryParse(reservationId);
        if (id.isEmpty()) {
            return Optional.empty();
        }
        return reservations.findByIdForUser(id.get(), session.requireUser().id());
    }

    public CancellationResult cancelMyReservation(String reservationId) {
        ReservationId id = ReservationId.tryParse(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(String.valueOf(reservationId)));
        return reservations.cancelForUser(id, clock.instant(), session.requireUser().id());
    }
}
