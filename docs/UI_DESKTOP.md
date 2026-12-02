# TESTING — Java Hotel Booking App

## 1. Test stack

Use JUnit 5. Use temporary SQLite database files for repository integration tests. Do not point automated tests at the user's real application database.

## 2. Domain unit tests

### DateRange
- check-out after check-in is valid.
- same-day range is invalid.
- reversed range is invalid.
- overlapping ranges return true.
- adjacent ranges return false.
- fully contained ranges return true.
- boundary examples match half-open semantics.

### Reservation
- new reservation is CONFIRMED.
- cancellation changes status to CANCELLED.
- cancellation records timestamp.
- repeated cancellation follows documented behavior.
- cancelled reservation is not blocking.

## 3. Application tests

- search returns available active rooms.
- search excludes overlapping confirmed bookings.
- search includes rooms when overlapping historical bookings are cancelled.
- valid booking returns an ID.
- invalid date range is rejected.
- inactive/missing room is rejected.
- overlapping booking is rejected.
- adjacent booking is accepted.
- cancellation releases availability.
- cancelled reservation remains retrievable.

## 4. SQLite integration tests

Use a temporary database file:
- schema initializes correctly;
- migrations can run from a clean database;
- reopening the database preserves data;
- foreign keys are enforced;
- date check constraints work;
- prepared statements safely handle guest input;
- cancellation updates rather than deletes;
- trigger, if implemented, blocks conflicting confirmed inserts.

## 5. Concurrency integration tests

Use multiple threads and separate SQLite connections against the same temporary database file. Synchronize the start of competing requests with a latch/barrier so the test genuinely creates contention.

Test:
- two same-date attempts for one room;
- two partially overlapping attempts;
- adjacent stays;
- cancelled booking followed by a new booking.

After all threads complete, query the database and assert no overlapping pair of CONFIRMED reservations exists for the same room.

At most one of two conflicting attempts should succeed. The other should receive the documented unavailable result or a clearly handled bounded-lock failure; it must never create a duplicate confirmed booking.

## 6. JavaFX tests

Where practical, add a small startup/smoke test and tests for presentation validation. Do not make all business logic tests require a JavaFX toolkit. The domain and application layers must be testable without launching the UI.

## 7. Test quality

- Tests must be deterministic.
- Use fixed dates or a controlled clock where timestamps matter.
- Clean temporary database files after tests.
- Avoid arbitrary sleeps as synchronization.
- Test externally observable behavior, not private implementation details.
- Run `mvn test` and report the real result.
