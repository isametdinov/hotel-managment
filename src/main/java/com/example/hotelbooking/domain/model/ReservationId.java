package com.example.hotelbooking.domain.model;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Collision-safe, human-readable reservation identifier such as
 * {@code R-9F1C4B7A22E3480FA6D4C1B0E5F72A31}.
 * <p>
 * The value is derived from a random UUID rather than a row count, so two concurrent
 * bookings can never receive the same identifier.
 */
public record ReservationId(String value) {

    private static final Pattern FORMAT = Pattern.compile("R-[0-9A-F]{32}");

    public ReservationId {
        Objects.requireNonNull(value, "value must not be null");
        value = value.trim().toUpperCase(Locale.ROOT);
    }

    public static ReservationId generate() {
        return new ReservationId("R-" + UUID.randomUUID().toString()
                .replace("-", "")
                .toUpperCase(Locale.ROOT));
    }

    /**
     * Parses staff input, returning empty when the text cannot be a reservation id.
     * Callers report "reservation not found" instead of a technical parsing error.
     */
    public static Optional<ReservationId> tryParse(String rawValue) {
        if (rawValue == null) {
            return Optional.empty();
        }
        String candidate = rawValue.trim().toUpperCase(Locale.ROOT);
        if (!FORMAT.matcher(candidate).matches()) {
            return Optional.empty();
        }
        return Optional.of(new ReservationId(candidate));
    }

    @Override
    public String toString() {
        return value;
    }
}
