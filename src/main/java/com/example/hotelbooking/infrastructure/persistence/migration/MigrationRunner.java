package com.example.hotelbooking.infrastructure.persistence.migration;

import com.example.hotelbooking.domain.exception.PersistenceException;
import com.example.hotelbooking.infrastructure.persistence.sqlite.SqliteConnectionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;

/**
 * Applies pending schema steps and records the applied version in
 * {@code PRAGMA user_version}.
 * <p>
 * Each step runs inside its own {@code BEGIN IMMEDIATE} transaction, so an
 * interrupted migration is rolled back instead of leaving half a schema behind.
 * Writing the journal mode to WAL happens once during initialization.
 */
public final class MigrationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(MigrationRunner.class);

    private final SqliteConnectionFactory connectionFactory;
    private final List<Migration> migrations;

    public MigrationRunner(SqliteConnectionFactory connectionFactory) {
        this(connectionFactory, SqliteSchema.migrations());
    }

    public MigrationRunner(SqliteConnectionFactory connectionFactory, List<Migration> migrations) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory, "connectionFactory");
        this.migrations = List.copyOf(Objects.requireNonNull(migrations, "migrations"));
    }

    /**
     * @return number of migrations applied during this call (0 when up to date)
     */
    public int migrate() {
        try (Connection connection = connectionFactory.open()) {
            enableWriteAheadLogging(connection);
            int currentVersion = readUserVersion(connection);
            int applied = 0;
            for (Migration migration : migrations) {
                if (migration.version() <= currentVersion) {
                    continue;
                }
                apply(connection, migration);
                applied++;
                LOG.info("Applied database migration {} ({}).", migration.version(), migration.name());
            }
            return applied;
        } catch (SQLException failure) {
            throw new PersistenceException("Preparing the hotel database failed.", failure);
        }
    }

    public int currentVersion() {
        try (Connection connection = connectionFactory.open()) {
            return readUserVersion(connection);
        } catch (SQLException failure) {
            throw new PersistenceException("Reading the database schema version failed.", failure);
        }
    }

    private void apply(Connection connection, Migration migration) throws SQLException {
        String sql = loadStatement(migration);
        execute(connection, "BEGIN IMMEDIATE");
        boolean committed = false;
        try {
            executeScript(connection, sql);
            // user_version is an integer literal from our own migration list, not user input.
            execute(connection, "PRAGMA user_version = " + migration.version());
            execute(connection, "COMMIT");
            committed = true;
        } finally {
            if (!committed) {
                try {
                    execute(connection, "ROLLBACK");
                } catch (SQLException ignored) {
                    // The connection is closed immediately; SQLite discards the transaction.
                }
            }
        }
    }

    private static String loadStatement(Migration migration) {
        String path = "/db/migrations/" + migration.resource();
        try (InputStream input = MigrationRunner.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalStateException("Missing migration resource " + path);
            }
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8).trim();
            if (sql.isEmpty()) {
                throw new IllegalStateException("Empty migration resource " + path);
            }
            return sql;
        } catch (IOException failure) {
            throw new IllegalStateException("Could not read migration resource " + path, failure);
        }
    }

    private static void enableWriteAheadLogging(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("PRAGMA journal_mode = WAL")) {
            if (resultSet.next()) {
                LOG.debug("SQLite journal mode is {}.", resultSet.getString(1));
            }
        }
    }

    private static void executeScript(Connection connection, String sql) throws SQLException {
        StringBuilder current = new StringBuilder();
        StringBuilder word = new StringBuilder();
        boolean singleQuoted = false;
        boolean doubleQuoted = false;
        boolean trigger = false;
        int triggerDepth = 0;

        try (Statement statement = connection.createStatement()) {
            for (int index = 0; index < sql.length(); index++) {
                char character = sql.charAt(index);
                if (!doubleQuoted && character == '\'') {
                    singleQuoted = !singleQuoted;
                } else if (!singleQuoted && character == '"') {
                    doubleQuoted = !doubleQuoted;
                }

                if (!singleQuoted && !doubleQuoted && Character.isLetter(character)) {
                    word.append(Character.toUpperCase(character));
                } else if (!singleQuoted && !doubleQuoted && word.length() > 0) {
                    String token = word.toString();
                    String prefix = current.toString().stripLeading().toUpperCase();
                    // A trigger body can contain semicolons; only its outer END completes the statement.
                    if (prefix.startsWith("CREATE TRIGGER")) {
                        trigger = true;
                        if ("BEGIN".equals(token)) {
                            triggerDepth++;
                        } else if ("END".equals(token) && triggerDepth > 0) {
                            triggerDepth--;
                        }
                    }
                    word.setLength(0);
                }

                if (character == ';' && !singleQuoted && !doubleQuoted
                        && (!trigger || triggerDepth == 0)) {
                    executeStatement(statement, current);
                    trigger = false;
                    triggerDepth = 0;
                    word.setLength(0);
                } else {
                    current.append(character);
                }
            }
            executeStatement(statement, current);
        }
    }

    private static void executeStatement(Statement statement, StringBuilder sql) throws SQLException {
        String statementText = sql.toString().trim();
        if (!statementText.isEmpty()) {
            statement.execute(statementText);
        }
        sql.setLength(0);
    }

    private static int readUserVersion(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("PRAGMA user_version")) {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
