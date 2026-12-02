package com.example.hotelbooking.application.port;

import com.example.hotelbooking.domain.model.Reservation;

/**
 * Local confirmation output for a committed reservation.
 * <p>
 * The first release logs the confirmation locally; a later email adapter can
 * implement this interface without changing booking rules.
 */
public interface NotificationSender {

    void sendBookingConfirmation(Reservation reservation);
}
