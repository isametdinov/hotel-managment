package com.example.hotelbooking.ui.navigation;

/**
 * Screens of the application, split by audience so a guest can never open the
 * administrator console and an administrator never lands in the guest flow.
 */
public enum NavSection {

    DASHBOARD("Overview", Audience.GUEST),
    ROOMS("Rooms", Audience.GUEST),
    AVAILABILITY("Availability", Audience.GUEST),
    NEW_RESERVATION("New reservation", Audience.GUEST),
    MY_RESERVATIONS("My reservations", Audience.GUEST),
    PROFILE("My profile", Audience.GUEST),
    FIND_RESERVATION("Find reservation", Audience.GUEST),

    ADMIN_DASHBOARD("Overview", Audience.ADMIN),
    ADMIN_ROOMS("Rooms & photos", Audience.ADMIN),
    ADMIN_RESERVATIONS("Reservations", Audience.ADMIN),

    SIGN_OUT("Sign out", Audience.ANY);

    public enum Audience { GUEST, ADMIN, ANY }

    private final String title;
    private final Audience audience;

    NavSection(String title, Audience audience) {
        this.title = title;
        this.audience = audience;
    }

    public String title() {
        return title;
    }

    public boolean belongsTo(Audience audience) {
        return this.audience == audience || this.audience == Audience.ANY;
    }
}
