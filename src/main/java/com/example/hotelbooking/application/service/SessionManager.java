package com.example.hotelbooking.application.service;

import com.example.hotelbooking.domain.model.AdminAccount;
import com.example.hotelbooking.domain.model.UserAccount;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * In-memory desktop session; stores only safe account projections.
 * <p>
 * A guest session and an administrator session are mutually exclusive: signing in on
 * one side clears the other, so the two dashboards can never be active at once.
 */
public final class SessionManager {

    private final AtomicReference<UserAccount> currentUser = new AtomicReference<>();
    private final AtomicReference<AdminAccount> currentAdmin = new AtomicReference<>();

    public Optional<UserAccount> currentUser() {
        return Optional.ofNullable(currentUser.get());
    }

    public UserAccount requireUser() {
        return currentUser().orElseThrow(() -> new IllegalStateException("Sign in is required."));
    }

    public void signIn(UserAccount user) {
        currentAdmin.set(null);
        currentUser.set(Objects.requireNonNull(user, "user must not be null"));
    }

    public Optional<AdminAccount> currentAdmin() {
        return Optional.ofNullable(currentAdmin.get());
    }

    public AdminAccount requireAdmin() {
        return currentAdmin().orElseThrow(
                () -> new IllegalStateException("Administrator sign-in is required."));
    }

    public void signInAdmin(AdminAccount admin) {
        currentUser.set(null);
        currentAdmin.set(Objects.requireNonNull(admin, "admin must not be null"));
    }

    public void signOut() {
        currentUser.set(null);
        currentAdmin.set(null);
    }

    public boolean isAuthenticated() {
        return currentUser.get() != null;
    }

    public boolean isAdmin() {
        return currentAdmin.get() != null;
    }
}
