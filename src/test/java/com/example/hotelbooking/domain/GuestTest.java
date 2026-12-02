package com.example.hotelbooking.domain;

import com.example.hotelbooking.domain.exception.InvalidGuestException;
import com.example.hotelbooking.domain.model.Guest;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GuestTest {

    @Test
    void nameWhitespaceIsNormalised() {
        Guest guest = Guest.register("  Maya   Karimova ", "maya@example.com");
        assertEquals("Maya Karimova", guest.name());
    }

    @Test
    void blankNameIsRejected() {
        assertThrows(InvalidGuestException.class, () -> Guest.register("   ", "maya@example.com"));
        assertThrows(InvalidGuestException.class, () -> Guest.register(null, "maya@example.com"));
    }

    @Test
    void emailIsRequiredAndValidated() {
        assertThrows(InvalidGuestException.class, () -> Guest.register("Maya", "  "));
        assertThrows(InvalidGuestException.class, () -> Guest.register("Maya", "maya-at-example"));
        assertThrows(InvalidGuestException.class, () -> Guest.register("Maya", "maya@example"));
    }

    @Test
    void phoneIsOptional() {
        Guest guest = Guest.register("Maya", "maya@example.com", "  ");
        assertNull(guest.phone());

        Guest withPhone = Guest.register("Maya", "maya@example.com", "+998 90 123 45 67");
        assertEquals("+998 90 123 45 67", withPhone.phone());
    }

    @Test
    void malformedPhoneIsRejected() {
        assertThrows(InvalidGuestException.class,
                () -> Guest.register("Maya", "maya@example.com", "call me"));
    }

    @Test
    void everyRegisteredGuestGetsItsOwnIdentifier() {
        UUID first = Guest.register("Maya", "maya@example.com").id();
        UUID second = Guest.register("Maya", "maya@example.com").id();
        assertNotEquals(first, second);
    }
}
