package com.example.hotelbooking.ui.validation;

import com.example.hotelbooking.domain.model.Room;

import java.time.LocalDate;

/**
 * Raw text and date values exactly as read from the form, before validation.
 */
public record ReservationInput(String guestName,
                               String guestEmail,
                               String guestPhone,
                               LocalDate checkIn,
                               LocalDate checkOut,
                               Room room) {
}
