package com.example.hotelbooking.domain;

import com.example.hotelbooking.domain.exception.InvalidDateRangeException;
import com.example.hotelbooking.domain.model.DateRange;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DateRangeTest {

    private static final LocalDate NOV_10 = LocalDate.of(2026, 11, 10);
    private static final LocalDate NOV_12 = LocalDate.of(2026, 11, 12);
    private static final LocalDate NOV_13 = LocalDate.of(2026, 11, 13);
    private static final LocalDate NOV_14 = LocalDate.of(2026, 11, 14);
    private static final LocalDate NOV_15 = LocalDate.of(2026, 11, 15);
    private static final LocalDate NOV_16 = LocalDate.of(2026, 11, 16);

    @Test
    void checkOutAfterCheckInIsValid() {
        DateRange stay = new DateRange(NOV_12, NOV_14);
        assertTrue(stay.isValid());
        assertEquals(2, stay.nights());
    }

    @Test
    void sameDayRangeIsRejected() {
        assertThrows(InvalidDateRangeException.class, () -> new DateRange(NOV_15, NOV_15));
        assertFalse(DateRange.isValidRange(NOV_15, NOV_15));
    }

    @Test
    void reversedRangeIsRejected() {
        assertThrows(InvalidDateRangeException.class, () -> new DateRange(NOV_14, NOV_12));
        assertFalse(DateRange.isValidRange(NOV_14, NOV_12));
    }

    @Test
    void nullDatesAreRejected() {
        assertThrows(NullPointerException.class, () -> new DateRange(null, NOV_14));
        assertThrows(NullPointerException.class, () -> new DateRange(NOV_12, null));
    }

    @Test
    void overlappingRangesAreDetectedInBothDirections() {
        DateRange first = new DateRange(NOV_12, NOV_14);
        DateRange second = new DateRange(NOV_13, NOV_15);

        assertTrue(first.overlaps(second));
        assertTrue(second.overlaps(first));
    }

    @Test
    void adjacentRangesDoNotOverlap() {
        DateRange first = new DateRange(NOV_12, NOV_14);
        DateRange second = new DateRange(NOV_14, NOV_16);

        assertFalse(first.overlaps(second));
        assertFalse(second.overlaps(first));
    }

    @Test
    void boundaryExamplesMatchHalfOpenSemantics() {
        DateRange base = new DateRange(NOV_12, NOV_14);

        assertTrue(base.overlaps(new DateRange(NOV_12, NOV_14)), "identical ranges overlap");
        assertFalse(base.overlaps(new DateRange(NOV_10, NOV_12)), "range ending at check-in does not overlap");
        assertTrue(base.overlaps(new DateRange(NOV_13, NOV_15)), "partial overlap is a conflict");
        assertTrue(base.overlaps(new DateRange(NOV_12, NOV_13)), "contained range overlaps");
    }

    @Test
    void nightsCountTheHalfOpenInterval() {
        assertEquals(1, new DateRange(NOV_12, NOV_13).nights());
        assertEquals(4, new DateRange(NOV_12, NOV_16).nights());
    }
}
