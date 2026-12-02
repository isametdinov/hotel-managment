package com.example.hotelbooking.ui;

import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.validation.ReservationInput;
import com.example.hotelbooking.ui.validation.ReservationInputValidator;
import com.example.hotelbooking.ui.validation.ValidationIssue;
import com.example.hotelbooking.ui.validation.ValidationOutcome;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationInputValidatorTest {

    private static final LocalDate NOV_12 = LocalDate.of(2026, 11, 12);
    private static final LocalDate NOV_14 = LocalDate.of(2026, 11, 14);
    private static final LocalDate NOV_15 = LocalDate.of(2026, 11, 15);
    private static final Room R7 = new Room(UUID.randomUUID(), "R7", RoomType.STANDARD, true);

    private final ReservationInputValidator validator = new ReservationInputValidator();

    @Test
    void validInputProducesDomainValues() {
        ValidationOutcome outcome = validator.validate(
                new ReservationInput("Maya Karimova", "maya@example.com", "", NOV_12, NOV_14, R7));

        assertTrue(outcome.isValid());
        assertEquals("Maya Karimova", outcome.guest().name());
        assertEquals(NOV_12, outcome.stay().checkIn());
        assertEquals(R7, outcome.room());
    }

    @Test
    void sameDayStayIsRejected() {
        ValidationOutcome outcome = validator.validate(
                new ReservationInput("Maya", "maya@example.com", "", NOV_15, NOV_15, R7));

        assertFalse(outcome.isValid());
        assertTrue(outcome.messageFor(ValidationIssue.Field.STAY).isPresent());
    }

    @Test
    void missingDatesAreRejected() {
        ValidationOutcome outcome = validator.validate(
                new ReservationInput("Maya", "maya@example.com", "", null, null, R7));

        assertFalse(outcome.isValid());
        assertTrue(outcome.messageFor(ValidationIssue.Field.STAY).isPresent());
    }

    @Test
    void nameAndEmailAreRequired() {
        ValidationOutcome outcome = validator.validate(
                new ReservationInput("  ", "  ", "", NOV_12, NOV_14, R7));

        assertFalse(outcome.isValid());
        assertTrue(outcome.messageFor(ValidationIssue.Field.GUEST_NAME).isPresent());
        assertTrue(outcome.messageFor(ValidationIssue.Field.GUEST_EMAIL).isPresent());
    }

    @Test
    void malformedEmailIsRejected() {
        ValidationOutcome outcome = validator.validate(
                new ReservationInput("Maya", "maya-at-example", "", NOV_12, NOV_14, R7));

        assertFalse(outcome.isValid());
        assertTrue(outcome.messageFor(ValidationIssue.Field.GUEST_EMAIL).isPresent());
    }

    @Test
    void malformedPhoneIsRejectedButEmptyPhoneIsAllowed() {
        ValidationOutcome invalid = validator.validate(
                new ReservationInput("Maya", "maya@example.com", "call me", NOV_12, NOV_14, R7));
        assertFalse(invalid.isValid());
        assertTrue(invalid.messageFor(ValidationIssue.Field.GUEST_PHONE).isPresent());

        ValidationOutcome valid = validator.validate(
                new ReservationInput("Maya", "maya@example.com", "  ", NOV_12, NOV_14, R7));
        assertTrue(valid.isValid());
    }

    @Test
    void roomIsRequired() {
        ValidationOutcome outcome = validator.validate(
                new ReservationInput("Maya", "maya@example.com", "", NOV_12, NOV_14, null));

        assertFalse(outcome.isValid());
        assertTrue(outcome.messageFor(ValidationIssue.Field.ROOM).isPresent());
    }
}
