package com.example.hotelbooking.config;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Resolves the SQLite database file used by the desktop installation.
 * <p>
 * The live database always lives outside the installation directory so that
 * uninstalling or upgrading the application never deletes hotel data. Resolution
 * order: system property, environment variable, per-user application data folder.
 */
public final class DatabasePaths {

    public static final String DATABASE_FILE_NAME = "hotel-booking.db";
    public static final String SYSTEM_PROPERTY = "hotelbooking.db.path";
    public static final String ENVIRONMENT_VARIABLE = "HOTEL_BOOKING_DB_PATH";
    public static final String APPLICATION_FOLDER = "HotelBookingApp";

    private DatabasePaths() {
    }

    public static Path resolveDatabaseFile() {
        String override = System.getProperty(SYSTEM_PROPERTY);
        if (isBlank(override)) {
            override = System.getenv(ENVIRONMENT_VARIABLE);
        }
        if (!isBlank(override)) {
            return Paths.get(override).toAbsolutePath();
        }

        String localAppData = System.getenv("LOCALAPPDATA");
        Path baseDirectory = isBlank(localAppData)
                ? Paths.get(System.getProperty("user.home"), ".local", "share")
                : Paths.get(localAppData);
        return baseDirectory.resolve(APPLICATION_FOLDER).resolve(DATABASE_FILE_NAME).toAbsolutePath();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
