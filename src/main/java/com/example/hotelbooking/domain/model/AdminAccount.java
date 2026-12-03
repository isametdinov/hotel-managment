package com.example.hotelbooking.domain.model;

import java.util.Objects;

/** Safe projection of a signed-in administrator; the password hash never leaves the repository. */
public record AdminAccount(String username, String displayName) {

    public AdminAccount {
        Objects.requireNonNull(username, "username must not be null");
        if (username.isBlank() || displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("Administrator account details are incomplete.");
        }
    }
}
