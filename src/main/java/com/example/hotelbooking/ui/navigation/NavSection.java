package com.example.hotelbooking.ui.navigation;

/**
 * Screens of the reception workspace.
 */
public enum NavSection {

    DASHBOARD("Front desk"),
    ROOMS("Rooms"),
    AVAILABILITY("Availability"),
    NEW_RESERVATION("New reservation"),
    FIND_RESERVATION("Find reservation");

    private final String title;

    NavSection(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}
