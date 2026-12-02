package com.example.hotelbooking;

import javafx.application.Application;

/**
 * Entry point of the desktop program.
 * <p>
 * This class deliberately does not extend {@link Application}: when JavaFX is loaded
 * from the application class path (as in the packaged build), the runtime refuses to
 * start if the main class itself is an {@code Application} subclass.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(HotelBookingApplication.class, args);
    }
}
