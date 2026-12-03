package com.example.hotelbooking.application.service;

import com.example.hotelbooking.application.port.UserRepository;
import com.example.hotelbooking.domain.model.UserAccount;
import com.example.hotelbooking.domain.model.UserProfile;

import java.time.Clock;
import java.util.Objects;
import java.util.regex.Pattern;

/** Profile read/update use cases; verified email is never changed through profile editing. */
public final class ProfileService {

    private static final Pattern PHONE = Pattern.compile("^[0-9+()\\-\\s]{5,25}$");

    private final UserRepository users;
    private final SessionManager session;
    private final Clock clock;

    public ProfileService(UserRepository users, SessionManager session, Clock clock) {
        this.users = Objects.requireNonNull(users, "users must not be null");
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public UserProfile currentProfile() {
        UserAccount account = session.requireUser();
        return users.findProfile(account.id()).orElseGet(() -> new UserProfile(
                account.id(), "", "", "", "", account.updatedAt()));
    }

    public UserProfile update(String firstName, String lastName, String phone,
                              String country, String city, String address) {
        UserAccount current = session.requireUser();
        if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("First and last name are required.");
        }
        String cleanPhone = phone == null ? "" : phone.trim();
        if (!cleanPhone.isEmpty() && !PHONE.matcher(cleanPhone).matches()) {
            throw new IllegalArgumentException("Enter a valid phone number.");
        }

        var now = clock.instant();
        UserAccount updatedAccount = new UserAccount(current.id(), firstName, lastName, current.email(),
                current.emailVerified(), current.createdAt(), now);
        UserProfile profile = new UserProfile(current.id(), cleanPhone, country, city, address, now);
        users.updateAccountProfile(updatedAccount, profile);
        session.signIn(updatedAccount);
        return profile;
    }
}
