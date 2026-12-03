package com.example.hotelbooking.application.service;

import org.mindrot.jbcrypt.BCrypt;

/** BCrypt password hashing with a work factor suitable for a local desktop account. */
public final class PasswordHasher {

    private static final int WORK_FACTOR = 12;

    public String hash(String password) {
        if (password == null) {
            throw new IllegalArgumentException("Password is required.");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(WORK_FACTOR));
    }

    public boolean matches(String password, String passwordHash) {
        if (password == null || passwordHash == null || passwordHash.isBlank()) {
            return false;
        }
        try {
            return BCrypt.checkpw(password, passwordHash);
        } catch (IllegalArgumentException malformedHash) {
            return false;
        }
    }
}
