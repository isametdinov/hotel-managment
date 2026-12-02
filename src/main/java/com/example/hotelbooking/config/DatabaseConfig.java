package com.example.hotelbooking.config;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Database settings for one application run.
 *
 * @param databaseFile      absolute path of the SQLite file
 * @param busyTimeoutMillis how long a writer waits for the database lock
 * @param migrateOnStartup  whether startup applies pending schema migrations
 */
public record DatabaseConfig(Path databaseFile, int busyTimeoutMillis, boolean migrateOnStartup) {

    public DatabaseConfig {
        Objects.requireNonNull(databaseFile, "databaseFile must not be null");
        if (busyTimeoutMillis < 0) {
            throw new IllegalArgumentException("busyTimeoutMillis must not be negative.");
        }
    }

    public static DatabaseConfig fromEnvironment() {
        return new DatabaseConfig(DatabasePaths.resolveDatabaseFile(), 5_000, true);
    }

    public static DatabaseConfig forFile(Path databaseFile) {
        return new DatabaseConfig(databaseFile, 5_000, true);
    }
}
