package com.example.hotelbooking.infrastructure.persistence.migration;

/**
 * One ordered schema step. Each step is exactly one SQL statement, loaded from
 * {@code /db/migrations/<resource>}, so no fragile SQL splitting is needed.
 *
 * @param version  schema version this step produces ({@code PRAGMA user_version})
 * @param name     short human-readable description for logs
 * @param resource classpath resource containing the statement
 */
public record Migration(int version, String name, String resource) {

    public Migration {
        if (version < 1) {
            throw new IllegalArgumentException("Migration version must be at least 1.");
        }
    }
}
