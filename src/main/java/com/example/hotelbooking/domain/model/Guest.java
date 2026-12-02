package com.example.hotelbooking.domain.model;

import com.example.hotelbooking.domain.exception.InvalidGuestException;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Guest details captured by reception. The primary key is a generated UUID so that
 * guest data can never change identity when a name or contact detail is corrected.
 * <p>
 * Email is required for a booking confirmation; phone is optional.
 */
public record Guest(UUID id, String name, String email, String phone) {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[0-9+()\\-\\s]{5,25}$");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    public Guest {
        Objects.requireNonNull(id, "id must not be null");
        name = normalizeName(name);
        email = normalizeOptional(email);
        phone = normalizeOptional(phone);

        if (email == null) {
            throw new InvalidGuestException("Guest email address is required.");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidGuestException("Guest email address is not valid: " + email);
        }
        if (phone != null && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new InvalidGuestException("Guest phone number is not valid: " + phone);
        }
    }

    public static Guest register(String name, String email) {
        return new Guest(UUID.randomUUID(), name, email, null);
    }

    public static Guest register(String name, String email, String phone) {
        return new Guest(UUID.randomUUID(), name, email, phone);
    }

    private static String normalizeName(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            throw new InvalidGuestException("Guest name is required.");
        }
        return WHITESPACE.matcher(rawName.trim()).replaceAll(" ");
    }

    private static String normalizeOptional(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }
        return rawValue.trim();
    }
}
