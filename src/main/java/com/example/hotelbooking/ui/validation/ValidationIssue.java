package com.example.hotelbooking.ui.validation;

import java.util.Objects;

/**
 * One presentation-level input problem, attached to the field it belongs to.
 */
public record ValidationIssue(Field field, String message) {

    public ValidationIssue {
        Objects.requireNonNull(field, "field must not be null");
        Objects.requireNonNull(message, "message must not be null");
    }

    public enum Field {
        GUEST_NAME,
        GUEST_EMAIL,
        GUEST_PHONE,
        STAY,
        ROOM
    }
}
