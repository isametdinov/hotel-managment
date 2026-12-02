package com.example.hotelbooking.domain.model;

import com.example.hotelbooking.domain.exception.InvalidDateRangeException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Immutable half-open stay interval {@code [checkIn, checkOut)}.
 * <p>
 * A stay from 12 November to 14 November occupies the nights of 12 and 13 November;
 * the next guest may check in on 14 November. The constructor is the single place
 * that enforces "check-out must be after check-in", so no other class can hold an
 * invalid range.
 */
public record DateRange(LocalDate checkIn, LocalDate checkOut) {

    public DateRange {
        Objects.requireNonNull(checkIn, "checkIn must not be null");
        Objects.requireNonNull(checkOut, "checkOut must not be null");
        if (!isValidRange(checkIn, checkOut)) {
            throw new InvalidDateRangeException(
                    "Check-out date must be after the check-in date (received "
                            + checkIn + " to " + checkOut + ").");
        }
    }

    /**
     * The single overlap/validity rule of the domain.
     */
    public static boolean isValidRange(LocalDate checkIn, LocalDate checkOut) {
        return checkIn != null
                && checkOut != null
                && checkOut.isAfter(checkIn);
    }

    /**
     * Invariant check. Always {@code true} for a constructed instance because the
     * constructor rejects invalid ranges; exposed for defensive callers.
     */
    public boolean isValid() {
        return isValidRange(checkIn, checkOut);
    }

    /**
     * Two stays overlap when each starts before the other ends:
     * {@code this.checkIn < other.checkOut && other.checkIn < this.checkOut}.
     * Adjacent stays (checkout day equal to the other check-in day) do not overlap.
     */
    public boolean overlaps(DateRange other) {
        Objects.requireNonNull(other, "other must not be null");
        return checkIn.isBefore(other.checkOut) && other.checkIn.isBefore(checkOut);
    }

    public long nights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    @Override
    public String toString() {
        long nights = nights();
        return checkIn + " to " + checkOut + " (" + nights + (nights == 1 ? " night" : " nights") + ")";
    }
}
