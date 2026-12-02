package com.example.hotelbooking.ui.navigation;

import com.example.hotelbooking.domain.model.Room;

import java.time.LocalDate;

/**
 * Navigation contract. Controllers ask the shell to change screens instead of
 * building one another or swapping scene roots directly.
 */
public interface Navigator {

    void show(NavSection section);

    /**
     * Opens the new-reservation screen with the stay and room chosen during an
     * availability search.
     */
    void startReservation(LocalDate checkIn, LocalDate checkOut, Room room);
}
