package com.example.hotelbooking.ui.validation;

import com.example.hotelbooking.domain.exception.DomainException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Presentation-level validation of the reservation form. Pure Java: it can be
 * tested without starting the JavaFX toolkit.
 */
public final class ReservationInputValidator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[0-9+()\\-\\s]{5,25}$");

    public ValidationOutcome validate(ReservationInput input) {
        List<ValidationIssue> issues = new ArrayList<>();

        String name = normalize(input.guestName());
        String email = normalize(input.guestEmail());
        String phone = normalize(input.guestPhone());

        if (name == null) {
            issues.add(new ValidationIssue(ValidationIssue.Field.GUEST_NAME, "Enter the guest name."));
        }
        if (email == null) {
            issues.add(new ValidationIssue(ValidationIssue.Field.GUEST_EMAIL, "Enter the guest email address."));
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            issues.add(new ValidationIssue(ValidationIssue.Field.GUEST_EMAIL,
                    "Enter a valid email address, for example maya@example.com."));
        }
        if (phone != null && !PHONE_PATTERN.matcher(phone).matches()) {
            issues.add(new ValidationIssue(ValidationIssue.Field.GUEST_PHONE,
                    "Enter a valid phone number or leave it empty."));
        }

        LocalDate checkIn = input.checkIn();
        LocalDate checkOut = input.checkOut();
        if (checkIn == null) {
            issues.add(new ValidationIssue(ValidationIssue.Field.STAY, "Choose a check-in date."));
        }
        if (checkOut == null) {
            issues.add(new ValidationIssue(ValidationIssue.Field.STAY, "Choose a check-out date."));
        }
        if (checkIn != null && checkOut != null && !DateRange.isValidRange(checkIn, checkOut)) {
            issues.add(new ValidationIssue(ValidationIssue.Field.STAY,
                    "Check-out must be after check-in; a stay needs at least one night."));
        }

        if (input.room() == null) {
            issues.add(new ValidationIssue(ValidationIssue.Field.ROOM, "Select the room to book."));
        }

        if (!issues.isEmpty()) {
            return new ValidationOutcome(issues, null, null, null);
        }

        try {
            Guest guest = Guest.register(name, email, phone);
            DateRange stay = new DateRange(checkIn, checkOut);
            return new ValidationOutcome(List.of(), guest, stay, input.room());
        } catch (DomainException domainFailure) {
            return new ValidationOutcome(
                    List.of(new ValidationIssue(ValidationIssue.Field.GUEST_NAME, domainFailure.getMessage())),
                    null, null, null);
        }
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
