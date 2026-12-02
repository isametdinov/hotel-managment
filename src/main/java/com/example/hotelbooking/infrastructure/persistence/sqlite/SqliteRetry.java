package com.example.hotelbooking.infrastructure.persistence.sqlite;

import com.example.hotelbooking.domain.exception.PersistenceException;

import java.sql.SQLException;

/**
 * Bounded retry for lock contention only.
 * <p>
 * Validation failures, booking conflicts and programming errors are never retried.
 */
final class SqliteRetry {

    private static final int MAX_ATTEMPTS = 4;
    private static final long BASE_BACKOFF_MILLIS = 40L;

    private SqliteRetry() {
    }

    interface SqlCall<T> {
        T call() throws SQLException;
    }

    static <T> T execute(String operation, SqlCall<T> call) {
        SQLException lastBusy = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return call.call();
            } catch (SQLException failure) {
                if (!SqliteErrors.isBusy(failure)) {
                    throw new PersistenceException(operation + " failed.", failure);
                }
                lastBusy = failure;
                pause(attempt);
            }
        }
        throw new PersistenceException(
                "The database is busy. Please try again in a moment.", lastBusy);
    }

    private static void pause(int attempt) {
        try {
            Thread.sleep(BASE_BACKOFF_MILLIS * attempt);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new PersistenceException("Interrupted while waiting for the database.", interrupted);
        }
    }
}
