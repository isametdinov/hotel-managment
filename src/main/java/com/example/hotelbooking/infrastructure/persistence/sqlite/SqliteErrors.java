package com.example.hotelbooking.infrastructure.persistence.sqlite;

import java.sql.SQLException;
import java.util.Locale;

/**
 * Translates SQLite result codes into the few situations the repositories treat
 * specially: lock contention, our overlap trigger and constraint violations.
 */
final class SqliteErrors {

    /** Primary SQLite result codes (the low byte of the extended code). */
    private static final int SQLITE_BUSY = 5;
    private static final int SQLITE_LOCKED = 6;
    private static final int SQLITE_CONSTRAINT = 19;
    private static final int SQLITE_CONSTRAINT_UNIQUE = 2067;

    private SqliteErrors() {
    }

    static boolean isBusy(SQLException failure) {
        int primaryCode = failure.getErrorCode() & 0xFF;
        if (primaryCode == SQLITE_BUSY || primaryCode == SQLITE_LOCKED) {
            return true;
        }
        String message = messageOf(failure);
        return message.contains("database is locked")
                || message.contains("database table is locked")
                || message.contains("sqlite_busy");
    }

    static boolean isConstraintViolation(SQLException failure) {
        return (failure.getErrorCode() & 0xFF) == SQLITE_CONSTRAINT;
    }

    /**
     * True when a unique constraint rejected the write. Used for duplicate room numbers;
     * foreign key and check failures share the primary code and must not match.
     */
    static boolean isUniqueViolation(SQLException failure) {
        return failure.getErrorCode() == SQLITE_CONSTRAINT_UNIQUE
                || messageOf(failure).contains("unique constraint failed");
    }

    /**
     * True when the overlap trigger aborted the statement. The trigger raises
     * {@code room_unavailable: ...}, which is distinguishable from foreign key
     * and check constraint failures.
     */
    static boolean isOverlapTriggerAbort(SQLException failure) {
        return messageOf(failure).contains("room_unavailable");
    }

    private static String messageOf(SQLException failure) {
        String message = failure.getMessage();
        return message == null ? "" : message.toLowerCase(Locale.ROOT);
    }
}
