package com.example.hotelbooking.domain.model;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Safe account projection; password hashes and authentication tokens never enter session state. */
public record UserAccount(UUID id, String firstName, String lastName, String email,
                          boolean emailVerified, Instant createdAt, Instant updatedAt) {

    public UserAccount {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        firstName = requiredName(firstName, "First name");
        lastName = requiredName(lastName, "Last name");
        if (email == null || !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        email = email.trim().toLowerCase(Locale.ROOT);
    }

    public String fullName() {
        return firstName + " " + lastName;
    }

    private static String requiredName(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.trim().replaceAll("\\s+", " ");
    }
}
