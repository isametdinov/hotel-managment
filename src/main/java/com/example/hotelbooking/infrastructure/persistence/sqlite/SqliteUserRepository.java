package com.example.hotelbooking.infrastructure.persistence.sqlite;

import com.example.hotelbooking.application.port.UserRepository;
import com.example.hotelbooking.domain.model.UserAccount;
import com.example.hotelbooking.domain.model.UserProfile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** SQLite account/profile persistence. Every value is bound through a prepared statement. */
public final class SqliteUserRepository implements UserRepository {

    private final SqliteConnectionFactory connectionFactory;

    public SqliteUserRepository(SqliteConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory, "connectionFactory");
    }

    @Override
    public UserAccount createLocal(UserAccount account, UserProfile profile, String passwordHash) {
        Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        return create(account, profile, passwordHash, null);
    }

    @Override
    public UserAccount createGoogle(UserAccount account, UserProfile profile, String providerSubject) {
        if (providerSubject == null || providerSubject.isBlank()) {
            throw new IllegalArgumentException("Google subject is required.");
        }
        return create(account, profile, null, providerSubject);
    }

    private UserAccount create(UserAccount account, UserProfile profile, String passwordHash,
                               String providerSubject) {
        Objects.requireNonNull(account, "account must not be null");
        Objects.requireNonNull(profile, "profile must not be null");
        if (!account.id().equals(profile.userId())) {
            throw new IllegalArgumentException("Profile must belong to the created account.");
        }
        try (Connection connection = connectionFactory.open()) {
            execute(connection, "BEGIN IMMEDIATE");
            boolean committed = false;
            try {
                try (PreparedStatement user = connection.prepareStatement(
                        "INSERT INTO users (id, first_name, last_name, email_normalized, password_hash,"
                                + " email_verified, account_status, created_at, updated_at)"
                                + " VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE', ?, ?)")) {
                    user.setString(1, account.id().toString());
                    user.setString(2, account.firstName());
                    user.setString(3, account.lastName());
                    user.setString(4, account.email());
                    user.setString(5, passwordHash);
                    user.setInt(6, account.emailVerified() ? 1 : 0);
                    user.setString(7, account.createdAt().toString());
                    user.setString(8, account.updatedAt().toString());
                    user.executeUpdate();
                }
                insertProfile(connection, profile);
                if (providerSubject != null) {
                    try (PreparedStatement oauth = connection.prepareStatement(
                            "INSERT INTO oauth_accounts (id, user_id, provider, provider_subject,"
                                    + " provider_email, created_at) VALUES (?, ?, 'GOOGLE', ?, ?, ?)")) {
                        oauth.setString(1, UUID.randomUUID().toString());
                        oauth.setString(2, account.id().toString());
                        oauth.setString(3, providerSubject);
                        oauth.setString(4, account.email());
                        oauth.setString(5, account.createdAt().toString());
                        oauth.executeUpdate();
                    }
                }
                execute(connection, "COMMIT");
                committed = true;
                return account;
            } finally {
                if (!committed) {
                    rollbackQuietly(connection);
                }
            }
        } catch (SQLException failure) {
            if (SqliteErrors.isUniqueViolation(failure)) {
                throw new IllegalStateException("An account with this email or Google identity already exists.");
            }
            throw new IllegalStateException("The account could not be saved.", failure);
        }
    }

    @Override
    public Optional<UserAccount> findByEmail(String normalizedEmail) {
        return queryUser("SELECT id, first_name, last_name, email_normalized, email_verified, created_at, updated_at"
                + " FROM users WHERE email_normalized = ?", normalizedEmail);
    }

    @Override
    public Optional<UserAccount> findByGoogleSubject(String providerSubject) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT u.id, u.first_name, u.last_name, u.email_normalized, u.email_verified,"
                             + " u.created_at, u.updated_at FROM users u JOIN oauth_accounts o"
                             + " ON o.user_id = u.id WHERE o.provider = 'GOOGLE' AND o.provider_subject = ?")) {
            statement.setString(1, providerSubject);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapUser(result)) : Optional.empty();
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The account could not be loaded.", failure);
        }
    }

    @Override
    public Optional<UserAccount> findById(UUID userId) {
        return queryUser("SELECT id, first_name, last_name, email_normalized, email_verified, created_at, updated_at"
                + " FROM users WHERE id = ?", userId.toString());
    }

    @Override
    public Optional<String> findPasswordHash(UUID userId) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT password_hash FROM users WHERE id = ?")) {
            statement.setString(1, userId.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.ofNullable(result.getString(1)) : Optional.empty();
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The credential could not be loaded.", failure);
        }
    }

    @Override
    public Optional<UserProfile> findProfile(UUID userId) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT user_id, phone, country, city, address, updated_at"
                             + " FROM user_profiles WHERE user_id = ?")) {
            statement.setString(1, userId.toString());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                return Optional.of(new UserProfile(UUID.fromString(result.getString("user_id")),
                        result.getString("phone"), result.getString("country"), result.getString("city"),
                        result.getString("address"), Instant.parse(result.getString("updated_at"))));
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The profile could not be loaded.", failure);
        }
    }

    @Override
    public void updateProfile(UserProfile profile) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO user_profiles (user_id, phone, country, city, address, updated_at)"
                             + " VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(user_id) DO UPDATE SET"
                             + " phone = excluded.phone, country = excluded.country, city = excluded.city,"
                             + " address = excluded.address, updated_at = excluded.updated_at")) {
            statement.setString(1, profile.userId().toString());
            statement.setString(2, profile.phone());
            statement.setString(3, profile.country());
            statement.setString(4, profile.city());
            statement.setString(5, profile.address());
            statement.setString(6, profile.updatedAt().toString());
            statement.executeUpdate();
        } catch (SQLException failure) {
            throw new IllegalStateException("The profile could not be saved.", failure);
        }
    }

    public void updateName(UUID userId, String firstName, String lastName, Instant updatedAt) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE users SET first_name = ?, last_name = ?, updated_at = ? WHERE id = ?")) {
            statement.setString(1, firstName);
            statement.setString(2, lastName);
            statement.setString(3, updatedAt.toString());
            statement.setString(4, userId.toString());
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("The account could not be found.");
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The profile could not be saved.", failure);
        }
    }

    public void updateAccountProfile(UserAccount account, UserProfile profile) {
        if (!account.id().equals(profile.userId())) {
            throw new IllegalArgumentException("Profile must belong to the account being updated.");
        }
        try (Connection connection = connectionFactory.open()) {
            execute(connection, "BEGIN IMMEDIATE");
            boolean committed = false;
            try {
                try (PreparedStatement user = connection.prepareStatement(
                        "UPDATE users SET first_name = ?, last_name = ?, updated_at = ? WHERE id = ?")) {
                    user.setString(1, account.firstName());
                    user.setString(2, account.lastName());
                    user.setString(3, account.updatedAt().toString());
                    user.setString(4, account.id().toString());
                    if (user.executeUpdate() == 0) {
                        throw new IllegalStateException("The account could not be found.");
                    }
                }
                try (PreparedStatement details = connection.prepareStatement(
                        "INSERT INTO user_profiles (user_id, phone, country, city, address, updated_at)"
                                + " VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(user_id) DO UPDATE SET"
                                + " phone = excluded.phone, country = excluded.country, city = excluded.city,"
                                + " address = excluded.address, updated_at = excluded.updated_at")) {
                    details.setString(1, profile.userId().toString());
                    details.setString(2, profile.phone());
                    details.setString(3, profile.country());
                    details.setString(4, profile.city());
                    details.setString(5, profile.address());
                    details.setString(6, profile.updatedAt().toString());
                    details.executeUpdate();
                }
                execute(connection, "COMMIT");
                committed = true;
            } finally {
                if (!committed) {
                    rollbackQuietly(connection);
                }
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The profile could not be saved.", failure);
        }
    }

    @Override
    public void updatePassword(UUID userId, String passwordHash, Instant updatedAt) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE users SET password_hash = ?, updated_at = ? WHERE id = ?")) {
            statement.setString(1, passwordHash);
            statement.setString(2, updatedAt.toString());
            statement.setString(3, userId.toString());
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("The account could not be found.");
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The password could not be changed.", failure);
        }
    }

    private Optional<UserAccount> queryUser(String sql, String key) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, key);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapUser(result)) : Optional.empty();
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The account could not be loaded.", failure);
        }
    }

    private static UserAccount mapUser(ResultSet result) throws SQLException {
        return new UserAccount(UUID.fromString(result.getString("id")), result.getString("first_name"),
                result.getString("last_name"), result.getString("email_normalized"),
                result.getInt("email_verified") == 1, Instant.parse(result.getString("created_at")),
                Instant.parse(result.getString("updated_at")));
    }

    private static void insertProfile(Connection connection, UserProfile profile) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO user_profiles (user_id, phone, country, city, address, updated_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?)")) {
            statement.setString(1, profile.userId().toString());
            statement.setString(2, profile.phone());
            statement.setString(3, profile.country());
            statement.setString(4, profile.city());
            statement.setString(5, profile.address());
            statement.setString(6, profile.updatedAt().toString());
            statement.executeUpdate();
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static void rollbackQuietly(Connection connection) {
        try {
            execute(connection, "ROLLBACK");
        } catch (SQLException ignored) {
            // Closing the connection discards any remaining transaction.
        }
    }
}
