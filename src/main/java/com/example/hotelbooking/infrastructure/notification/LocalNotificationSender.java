package com.example.hotelbooking.infrastructure.notification;

import com.example.hotelbooking.application.port.NotificationSender;
import com.example.hotelbooking.domain.model.Reservation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * Local confirmation adapter: records the staff-facing confirmation in the log.
 * <p>
 * A desktop installation must not depend on an internet connection to complete a
 * booking, so no remote channel is used here.
 */
public final class LocalNotificationSender implements NotificationSender {

    private static final Logger LOG = LoggerFactory.getLogger(LocalNotificationSender.class);

    @Override
    public void sendBookingConfirmation(Reservation reservation) {
        Objects.requireNonNull(reservation, "reservation must not be null");
        LOG.info("Booking confirmed {}: guest='{}', room={}, stay={}, status={}",
                reservation.id().value(),
                reservation.guest().name(),
                reservation.room().number(),
                reservation.stay(),
                reservation.status());
    }
}
