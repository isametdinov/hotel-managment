# REQUIREMENTS — Hotel Booking Desktop App

## 1. Purpose

Provide a small hotel's reception staff with a desktop application for managing room availability and reservations. The application runs locally on a Windows computer and persists data in SQLite.

## 2. Users and operating context

Primary user: hotel receptionist / staff member operating the desktop application.

Version 1 does not require guest self-service, online accounts, internet access, payment processing or remote access. Guest information is entered by staff.

## 3. Functional requirements

| ID | Requirement | Acceptance example |
|---|---|---|
| FR-01 | Display rooms | R7 Standard and R8 Deluxe appear in the room list |
| FR-02 | Search availability | Search Nov 12–14 returns rooms without confirmed overlapping reservations |
| FR-03 | Validate dates | Nov 15–15 is rejected |
| FR-04 | Create reservation | Maya books R7 Nov 12–14 and receives a reservation ID |
| FR-05 | Prevent clashes | Omar requests R7 Nov 13–15 and receives an unavailable result |
| FR-06 | Permit adjacent stays | Nora requests R7 Nov 14–16 and is accepted if no other conflict exists |
| FR-07 | Cancel reservation | Cancelling R101 changes status to CANCELLED |
| FR-08 | Retain history | R101 can still be found after cancellation |
| FR-09 | Release availability | Cancelled reservations no longer block their dates |
| FR-10 | Find reservation | Staff can search using a reservation ID |
| FR-11 | Persist data | Reservations remain after application restart |
| FR-12 | Clear feedback | UI explains success, invalid input, missing reservation and booking conflict |

## 4. Domain rules

### Stay dates
- Check-in is inclusive.
- Check-out is exclusive.
- `checkOut` must be after `checkIn`.
- Stay uses `LocalDate`; time-of-day is outside version 1.

### Overlap
Two date ranges overlap when:

`first.start < second.end && second.start < first.end`

Examples:
- Nov 12–14 vs Nov 13–15: overlap.
- Nov 12–14 vs Nov 14–16: no overlap.
- Nov 12–14 vs Nov 10–12: no overlap.
- Nov 12–14 vs Nov 12–14: overlap.

### Room blocking
Only CONFIRMED reservations block a room. CANCELLED reservations are retained but ignored by availability checks.

### Reservation ID
Use a collision-safe identifier, such as UUID-based ID or a database-generated integer with a readable prefix. Do not use `count() + 1`.

## 5. Non-functional requirements

- Reliability: no overlapping confirmed reservations.
- Persistence: SQLite database survives restarts.
- Maintainability: clear packages and responsibilities.
- Usability: simple reception workflow and readable validation.
- Responsiveness: database operations must not freeze the JavaFX UI thread.
- Portability: Java 17+ development; Windows EXE packaging.
- Privacy: store only necessary guest details; do not log full guest data unnecessarily.

## 6. Out of scope for version 1

- Website or web UI.
- SaaS / cloud hosting.
- REST API or HTTP server.
- Online payment processing.
- Dynamic pricing, discounts or coupons.
- Multiple hotel branches.
- Housekeeping and maintenance workflows.
- Guest mobile application.
- Multi-computer shared database deployment.
- AI functionality.

## 7. Acceptance scenarios

### Scenario A — Successful booking
Given R7 is free from Nov 12 to Nov 14, when staff books it for Maya, then the app saves a CONFIRMED reservation and displays its ID.

### Scenario B — Overlapping booking
Given R7 is confirmed for Maya Nov 12–14, when staff tries to book R7 Nov 13–15 for Omar, then the app rejects the booking as unavailable.

### Scenario C — Adjacent booking
Given R7 is confirmed for Maya Nov 12–14, when staff books R7 Nov 14–16 for Nora, then the app accepts the booking.

### Scenario D — Invalid dates
Given staff selects Nov 15 as both check-in and check-out, when they submit, then the app rejects the request and does not write a reservation.

### Scenario E — Cancellation
Given R101 is confirmed, when staff cancels it, then the status becomes CANCELLED, the record remains retrievable and the room dates become available.

### Scenario F — Persistence
Given R101 has been saved, when the application is closed and reopened, then R101 can still be retrieved.

### Scenario G — Concurrent attempts
Given two threads attempt overlapping bookings for the same room, when both execute, then at most one reservation is CONFIRMED.
