package com.example.hotelbooking.application.result;

import com.example.hotelbooking.domain.model.ReservationId;

import java.time.Instant;
import java.util.Objects;

/**
 * Outcome of a cancellation request. Both variants are normal business answers,
 * so neither is reported as an error.
 */
public sealed interface CancellationResult
        permits CancellationResult.Cancelled, CancellationResult.AlreadyCancelled {

    ReservationId reservationId();

    /**
     * The reservation moved from CONFIRMED to CANCELLED during this request.
     */
    record Cancelled(ReservationId reservationId, Instant cancelledAt) implements CancellationResult {

        public Cancelled {
            Objects.requireNonNull(reservationId, "reservationId must not be null");
            Objects.requireNonNull(cancelledAt, "cancelledAt must not be null");
        }
    }

    /**
     * The reservation was already cancelled; nothing changed and the history stays intact.
     */
    record AlreadyCancelled(ReservationId reservationId) implements CancellationResult {

        public AlreadyCancelled {
            Objects.requireNonNull(reservationId, "reservationId must not be null");
        }
    }
}
