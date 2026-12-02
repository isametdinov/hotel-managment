package com.example.hotelbooking.ui.validation;

import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Guest;
import com.example.hotelbooking.domain.model.Room;

import java.util.List;
import java.util.Optional;

/**
 * Result of validating the reservation form. On success it carries the constructed
 * domain values, so the controller never assembles half-valid objects.
 */
public record ValidationOutcome(List<ValidationIssue> issues, Guest guest, DateRange stay, Room room) {

    public ValidationOutcome {
        issues = List.copyOf(issues);
    }

    public boolean isValid() {
        return issues.isEmpty();
    }

    public Optional<String> messageFor(ValidationIssue.Field field) {
        return issues.stream()
                .filter(issue -> issue.field() == field)
                .map(ValidationIssue::message)
                .findFirst();
    }
}
