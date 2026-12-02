# BACKEND — Domain Model and Application Services

In this desktop project, “backend” means the internal domain, application and persistence logic. It is not a remote server.

## 1. Guest

Suggested fields:
- `UUID id`
- `String name`
- `String email`
- optional phone number

Rules:
- Name must not be blank.
- Email should be validated reasonably if supplied/required.
- Normalize whitespace.
- Avoid using email as the database primary key.

Keep guest validation in a focused validator or constructor/factory. Do not place JavaFX validation controls in this class.

## 2. Room

Suggested fields:
- `UUID id`
- `String number` (e.g. R7)
- `RoomType type` (e.g. STANDARD, DELUXE)
- `boolean active`

Rules:
- Room number is required and unique.
- Inactive rooms cannot be newly reserved.
- Room availability is date-dependent; do not store a mutable `available` boolean as the source of truth.

## 3. DateRange

Immutable value object:
- `LocalDate checkIn`
- `LocalDate checkOut`

Methods:
- `boolean isValid()`
- `boolean overlaps(DateRange other)`
- optional getters / record accessors

Rules:
- Reject null dates.
- Reject `checkOut <= checkIn`.
- Use half-open interval semantics `[checkIn, checkOut)`.
- Formula: `checkIn.isBefore(other.checkOut) && other.checkIn.isBefore(checkOut)`.

Prefer a Java record if validation in its compact constructor is suitable:
`public record DateRange(LocalDate checkIn, LocalDate checkOut) { ... }`

## 4. Reservation

Suggested fields:
- `String id`
- `Guest guest`
- `Room room`
- `DateRange stay`
- `ReservationStatus status`
- `Instant createdAt`
- nullable `Instant cancelledAt`

Methods:
- `boolean isBlocking()`
- `void cancel(Instant cancelledAt)`

Rules:
- New reservation is CONFIRMED.
- Cancellation changes it to CANCELLED and records timestamp.
- Do not physically delete a cancelled reservation.
- Define repeated cancellation behavior consistently; recommended: idempotent cancellation result or explicit `AlreadyCancelled` result.
- Do not expose a public setter that allows arbitrary status changes.

## 5. Enums and result types

Use enums for `ReservationStatus` and `RoomType`.

Use typed results or focused exceptions. Example:
- `BookingResult` containing reservation details / ID.
- `AvailabilityResult` containing selected date range and rooms.
- `BookingException` hierarchy or domain-specific exceptions.

Do not use magic strings like `"Unavailable"` throughout the codebase.

## 6. BookingService

The service coordinates the use cases:
- `List<Room> findFreeRooms(DateRange stay)`
- `BookingResult reserve(Guest guest, UUID roomId, DateRange stay)`
- `CancellationResult cancel(String reservationId)`
- `Optional<Reservation> findReservation(String reservationId)`

Responsibilities:
- Validate use-case input.
- Ask repository to perform authoritative booking operation.
- Return clear results.
- Trigger notification only after successful commit or use a reliable local outbox strategy if implemented.

It must not:
- Create SQL statements.
- Know about JavaFX controls.
- Open dialogs.
- Build database file paths.
- Directly depend on a specific email provider.

## 7. Repository

The repository abstraction should support:
- room listing / lookup;
- availability search;
- atomic reservation creation;
- reservation lookup;
- cancellation update.

Prefer a method such as `createReservationIfAvailable(...)` whose implementation owns the protected transaction. Avoid exposing a public `hasOverlap()` followed later by an unrelated `save()` as the only safety mechanism.

## 8. NotificationSender

Define a small interface such as:
`void sendBookingConfirmation(Reservation reservation)`

For the initial local desktop release, a simple local confirmation adapter may log or return a notification result. Do not make external email delivery a required dependency. If email is added later, implement it behind this interface and handle provider failures separately from committed reservations.

## 9. ID generation

Use UUIDs or a collision-safe database-generated sequence. A readable ID such as `R-` plus a shortened UUID is acceptable if collision risk is handled. Never derive the next ID from row count.
