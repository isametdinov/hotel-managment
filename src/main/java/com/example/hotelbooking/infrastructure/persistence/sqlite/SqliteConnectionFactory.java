package com.example.hotelbooking.infrastructure.persistence.sqlite;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/**
 * Opens JDBC connections to the local SQLite database.
 * <p>
 * Every connection enables foreign key enforcement and a bounded busy timeout so
 * that a second writer waits for the current writer instead of failing at once.
 * The driver's auto-commit flag stays true for the life of the connection; write
 * transactions are controlled explicitly with {@code BEGIN IMMEDIATE}, {@code COMMIT}
 * and {@code ROLLBACK} in {@link SqliteReservationRepository}.
 */
public final class SqliteConnectionFactory {

    private final Path databaseFile;
    private final int busyTimeoutMillis;

    public SqliteConnectionFactory(Path databaseFile, int busyTimeoutMillis) {
        this.databaseFile = Objects.requireNonNull(databaseFile, "databaseFile must not be null")
                .toAbsolutePath();
        if (busyTimeoutMillis < 0) {
            throw new IllegalArgumentException("busyTimeoutMillis must not be negative.");
        }
        this.busyTimeoutMillis = busyTimeoutMillis;
        createParentDirectory();
    }

    public Path databaseFile() {
        return databaseFile;
    }

    public Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl());
        boolean ready = false;
        try {
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                // The timeout is an int, so it can be interpolated safely.
                statement.execute("PRAGMA busy_timeout = " + busyTimeoutMillis);
            }
            ready = true;
            return connection;
        } finally {
            if (!ready) {
                connection.close();
            }
        }
    }

    private String jdbcUrl() {
        return "jdbc:sqlite:" + databaseFile.toString().replace('\\', '/');
    }

    private void createParentDirectory() {
        Path parent = databaseFile.getParent();
        if (parent == null) {
            return;
        }
        try {
            Files.createDirectories(parent);
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("Could not create the database directory " + parent, failure);
        }
    }
}
