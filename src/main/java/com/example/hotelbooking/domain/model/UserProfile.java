package com.example.hotelbooking.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Contact details reusable by a signed-in guest without coupling them to a booking. */
public record UserProfile(UUID userId, String phone, String country, String city,
                          String address, Instant updatedAt) {

    public UserProfile {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        phone = clean(phone);
        country = clean(country);
        city = clean(city);
        address = clean(address);
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
