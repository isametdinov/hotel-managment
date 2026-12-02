# Room management

This document describes the room management screen added after the first release of the
reception application. It covers what staff can do, the rules behind it, where the code lives,
and how the feature was verified.

## Why it exists

The first release seeded two rooms (`R7` Standard, `R8` Deluxe) through migration `V8` and showed
them in a read-only table. A real hotel needs to register its own rooms and take a room out of
service when it is renovated or closed, without editing the database by hand and without
reinstalling the application.

## What the screen does

The **Rooms** page (`NavSection.ROOMS`) now has three parts:

1. **Room table** — number, category and `Active` / `Inactive`, refreshed from the database.
2. **Add a room** — room number, category and an *Add room* button. The new room is active.
3. **Selected room** — choose a row, then change its category (*Save category*) or take it out of
   and back into service (*Deactivate* / *Activate*).

Feedback appears below the section in green (success) or red (rejected input, duplicate number,
database unavailable). Every action runs on the background database executor, so the window stays
responsive.

## Rules

| Rule | Behaviour |
|---|---|
| Room number | Required, 1–10 characters, letters, digits or dashes; trimmed and stored upper case. `r9` becomes `R9`. |
| Unique number | Enforced by the `rooms.number UNIQUE` constraint from migration `V1`. A duplicate is reported as a domain failure, not a database error. |
| New rooms | Always created active. |
| Category | `Standard` or `Deluxe`, stored as the enum name in the `type` column. |
| Deactivation | Sets `is_active = 0`. The room disappears from availability search and cannot be booked (`RoomInactiveException`), but stays in the room list and keeps every reservation already made for it. |
| Reactivation | Sets `is_active = 1`; the room becomes bookable again subject to the overlap rule. |
| Deleting | Deliberately not supported. Reservations reference `rooms.id`; deleting a room would either break history or require cascading deletes. |
| Renumbering | Not offered in the UI. Reservations join the `rooms` row, so renaming would also change the room number shown on past reservations; a rename should be a deliberate data operation, not a click on this screen. |
| Existing bookings when a room is deactivated | Honoured. Deactivation only blocks *new* bookings; reception can still look up and cancel the existing ones. |

Category and active state are independent: a Deluxe room can be inactive, and reactivating it does
not change its category.

## Where the code lives

| Concern | File |
|---|---|
| Domain failure for bad input | `domain/exception/InvalidRoomException.java` |
| Domain failure for a taken number | `domain/exception/DuplicateRoomNumberException.java` |
| Port (use-case contract) | `application/port/RoomRepository.java` — `add`, `update` added |
| Use cases | `application/service/BookingService.java` — `addRoom`, `changeRoomType`, `setRoomActive` |
| SQL | `infrastructure/persistence/sqlite/SqliteRoomRepository.java` |
| Constraint translation | `infrastructure/persistence/sqlite/SqliteErrors.java` — `isUniqueViolation` |
| Screen | `ui/view/RoomListView.java` |
| Interaction | `ui/controller/RoomController.java` |

No schema migration was required: `rooms` already had `id`, `number UNIQUE`, `type` with a
`CHECK`, and `is_active` with a `CHECK` (migration `V1`). The feature only adds the write path.

## Layering

The screen follows the same direction as the rest of the application:

```
RoomListView (JavaFX controls only)
    └── RoomController (validation of intent, threading, messages)
            └── BookingService (use cases, room-number rule)
                    └── RoomRepository (port)
                            └── SqliteRoomRepository (SQL, constraint mapping)
```

The view owns no SQL and no repository; the service imports no JavaFX; the domain validates itself
through the `Room` record. `SqliteRoomRepository` is the only place that writes `rooms` rows.

## Failure messages

| Situation | Message |
|---|---|
| Blank or malformed number | *Enter a room number of 1 to 10 letters, digits or dashes, for example R7.* |
| Number already used | *Room R7 already exists. Choose a different room number.* |
| Room vanished between list and save | *The requested room does not exist.* (`RoomNotFoundException`) |
| Database busy or unavailable | *The hotel database is unavailable right now. Please try again in a moment.* |

Messages are produced in the domain/application layer and rendered by `UiErrorMapper`; SQL text and
stack traces never reach the screen.

## Consistency notes

- Adding a room is a single `INSERT`; no transaction is needed because one row is one statement.
- Changing category or active state is a single `UPDATE` with a null-check on the affected row
  count, so a room removed by another copy of the application is reported instead of silently
  ignored.
- Room writes do not participate in the booking transaction. They cannot break the overlap
  invariant: deactivating a room does not touch reservations, and the guard triggers only fire on
  `reservations` writes.
- `SqliteRetry` still applies, so a transient `SQLITE_BUSY` is retried up to four times; a unique
  violation is never retried.

## Verification

- `mvn test` — **70 tests, 0 failures** (was 60). New coverage:
  - `BookingServiceTest`: number normalization, malformed number, duplicate number, category
    change, deactivation leaving availability but staying in the list, unknown room.
  - `SqliteRepositoryIntegrationTest`: inserted room persisted and ordered, duplicate number
    rejected by the unique constraint, deactivation persisted and removed from availability,
    unknown room reported as not found.
- `mvn javafx:run -Djavafx.args=--self-check` — builds and lays out the whole scene, including the
  new room management controls, without showing a window.
- `packaging\package-windows.ps1` — rebuilds the Windows application image in
  `target\dist\HotelBookingApp` from the current sources. The packaged launcher run with
  `--self-check` reports `SELF-CHECK OK scene=1180x780` and exits 0, and the jar inside the image
  contains the room management classes.

Not verified: no window was opened and no control was clicked in this environment, so the visual
layout and the click-through of the new screen have not been inspected. To check them manually:

1. Start the application (`mvn javafx:run`, or the packaged EXE).
2. Open **Rooms**, enter `R9`, choose *Deluxe*, click **Add room** — the row appears.
3. Select `R9`, change the category to *Standard*, click **Save category**.
4. Select `R9`, click **Deactivate** — status becomes *Inactive*.
5. Open **Availability**, search a stay — `R9` is absent.
6. Return to **Rooms**, select `R9`, click **Activate** — it is bookable again.
7. Try adding `R7` again — the duplicate message appears and no second row is created.

## Possible next steps

- Rename a room with an explicit warning about historical reservations.
- Bulk import of a room list from a CSV file.
- Soft-delete ("retired") state in addition to active/inactive.
