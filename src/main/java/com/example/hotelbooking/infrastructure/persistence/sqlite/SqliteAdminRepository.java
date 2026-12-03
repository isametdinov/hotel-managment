package com.example.hotelbooking.infrastructure.persistence.sqlite;

import com.example.hotelbooking.application.port.AdminRepository;
import com.example.hotelbooking.domain.model.AdminAccount;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** SQLite persistence for the administrator console accounts. */
public final class SqliteAdminRepository implements AdminRepository {

    private final SqliteConnectionFactory connectionFactory;

    public SqliteAdminRepository(SqliteConnectionFactory connectionFactory) {
        this.connectionFactory = Objects.requireNonNull(connectionFactory, "connectionFactory");
    }

    @Override
    public boolean hasAnyAdmin() {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM admin_accounts LIMIT 1");
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next();
        } catch (SQLException failure) {
            throw new IllegalStateException("The administrator accounts could not be read.", failure);
        }
    }

    @Override
    public void create(String username, String displayName, String passwordHash, Instant createdAt) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO admin_accounts (username, password_hash, display_name, created_at)"
                             + " VALUES (?, ?, ?, ?)")) {
            statement.setString(1, username);
            statement.setString(2, passwordHash);
            statement.setString(3, displayName);
            statement.setString(4, createdAt.toString());
            statement.executeUpdate();
        } catch (SQLException failure) {
            throw new IllegalStateException("The administrator account could not be created.", failure);
        }
    }

    @Override
    public Optional<AdminAccount> findByUsername(String username) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT username, display_name FROM admin_accounts WHERE username = ?")) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(new AdminAccount(resultSet.getString("username"),
                                resultSet.getString("display_name")))
                        : Optional.empty();
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The administrator account could not be loaded.", failure);
        }
    }

    @Override
    public Optional<String> findPasswordHash(String username) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT password_hash FROM admin_accounts WHERE username = ?")) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.ofNullable(resultSet.getString(1)) : Optional.empty();
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The administrator credential could not be loaded.", failure);
        }
    }

    @Override
    public void recordSignIn(String username, Instant signedInAt) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE admin_accounts SET last_login_at = ? WHERE username = ?")) {
            statement.setString(1, signedInAt.toString());
            statement.setString(2, username);
            statement.executeUpdate();
        } catch (SQLException failure) {
            throw new IllegalStateException("The administrator sign-in could not be recorded.", failure);
        }
    }

    @Override
    public void updatePassword(String username, String passwordHash, Instant updatedAt) {
        try (Connection connection = connectionFactory.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE admin_accounts SET password_hash = ?, created_at = created_at WHERE username = ?")) {
            statement.setString(1, passwordHash);
            statement.setString(2, username);
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("The administrator account could not be found.");
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("The administrator password could not be changed.", failure);
        }
    }
}
