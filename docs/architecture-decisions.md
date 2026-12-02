# Architecture decisions

Decisions taken while implementing the hotel booking desktop application. Each entry records the
context, the decision and the consequence.

## ADR-01 — JavaFX for a native desktop UI

**Context:** reception staff need a program they launch on a Windows computer; no browser or
web server is allowed.

**Decision:** JavaFX 21 (latest 21.x patch, 21.0.8), controls built in Java rather than FXML,
one JavaFX CSS stylesheet (`ui/style/app.css`).

**Consequence:** the UI is a native window; no HTML, HTTP or JavaScript exists in the project.
FXML was not used because building the views in Java keeps layout, validation wiring and
controller construction in one compile-checked place for this project size.

## ADR-02 — SQLite with the Xerial JDBC driver

**Context:** a small hotel, one reception computer, no database server to install.

**Decision:** SQLite via `org.xerial:sqlite-jdbc`, one file per installation, foreign keys and a
busy timeout enabled on every connection, WAL journal mode set once during initialization.

**Consequence:** zero administration and full persistence across restarts, but the deployment is a
single writer installation. A database file shared over a network by several computers is not a
supported deployment model; that case would require a client/server database.

## ADR-03 — Database file outside the installation directory

**Context:** reinstalling or uninstalling the application must not destroy hotel data.

**Decision:** `%LOCALAPPDATA%\HotelBookingApp\hotel-booking.db`, resolved by
`config.DatabasePaths`, with overrides through the `hotelbooking.db.path` system property and the
`HOTEL_BOOKING_DB_PATH` environment variable. The window status bar shows the resolved path.

**Consequence:** upgrades replace program files only. Backup is a file copy while the app is closed.

## ADR-04 — One serialized booking transaction is the only availability authority

**Context:** a check-then-insert flow allows two receptionists to confirm overlapping stays for the
same room.

**Decision:** `SqliteReservationRepository.createReservationIfAvailable` performs
`BEGIN IMMEDIATE` (with JDBC auto-commit left enabled), then checks for a confirmed overlapping
reservation, inserts, and commits. `BookingService` exposes no "check then save" pair, so callers
cannot bypass the guarantee. UI availability search calls a separate read query and is documented
as informational.

**Consequence:** concurrent writers serialize on SQLite's single writer lock; the second writer
sees the committed row and returns `RoomUnavailableException`. Verified by
`ConcurrentBookingIntegrationTest` with two threads on separate connections and a start barrier.

**Note on the driver:** `Connection.setAutoCommit(false)` starts a deferred transaction in the
Xerial driver, so the immediate lock cannot be requested afterwards. The repository therefore keeps
auto-commit enabled and issues explicit `BEGIN IMMEDIATE` / `COMMIT` / `ROLLBACK` statements, with
`try/finally` rollback that never masks the original failure.

## ADR-05 — Database trigger as defense in depth

**Context:** a future code path or manual SQL could insert an overlapping confirmed row.

**Decision:** `trg_reservations_no_overlap_insert` and `trg_reservations_no_overlap_update` abort
any write that would produce an overlapping pair of confirmed reservations for one room. The trigger
message is prefixed `room_unavailable:` so the repository can map it to the domain conflict.

**Consequence:** the invariant holds even outside the service. The trigger is a guard, not a
replacement for the serialized transaction.

## ADR-06 — Busy handling is bounded and narrow

**Context:** SQLite may return `SQLITE_BUSY` / `SQLITE_LOCKED` while another writer commits.

**Decision:** every connection sets `busy_timeout` (5 000 ms). `SqliteRetry` retries only busy and
locked failures, at most four attempts with linear backoff, and otherwise reports a friendly
"database is busy" persistence failure. Validation failures, conflicts and programming errors are
never retried.

**Consequence:** a transient lock resolves invisibly; a persistent lock produces one clear message
instead of a stack trace.

## ADR-07 — Migration steps are one SQL statement per file

**Context:** a `.sql` script splitter is fragile: the overlap trigger body contains semicolons.

**Decision:** `db/migrations/Vn__name.sql` contains exactly one statement, and `MigrationRunner`
applies it inside `BEGIN IMMEDIATE`, then records `PRAGMA user_version`. No SQL parsing takes place.

**Consequence:** triggers and multi-line statements are safe to ship. A migration that needs several
statements becomes several numbered files. Verified by `SqliteRepositoryIntegrationTest`
(idempotent second run, version 8).

## ADR-08 — Immutable domain model

**Context:** a status setter permits program code to create inconsistent reservations.

**Decision:** `Reservation.cancel(Instant)` returns a new cancelled instance and throws
`ReservationAlreadyCancelledException` when already cancelled. The repository performs the
database update and returns `CancellationResult` (`Cancelled` or `AlreadyCancelled`), so repeated
cancellation is a normal, reported outcome rather than an error in the UI.

**Consequence:** status transitions are explicit; the row is updated, never deleted.

## ADR-09 — Email required, phone optional

**Context:** the specification allows either contact field depending on the chosen requirement.

**Decision:** guest email is required and validated; phone is optional but validated when present.
Guest records are keyed by a generated UUID, never by email.

**Consequence:** a confirmation always has a contact address. A changing email never changes the
guest's identity.

## ADR-10 — JavaFX threading boundary

**Decision:** `UiExecutor` owns a fixed pool of two daemon threads; every repository call runs
there, results return through `Platform.runLater`. Controllers only read controls, validate input
and render results.

**Consequence:** the window never freezes during database work, and there is no thread per button
click. The pool is shut down in `Application.stop()`.

## ADR-11 — Package namespace

The specification pack uses `com.example.hotelbooking` as a placeholder and asks the owner to choose
a stable namespace. No owner namespace was provided, so the placeholder is used consistently in the
Maven coordinates and every package. Renaming later is a mechanical package/`pom.xml` change.

## ADR-12 — Verification honesty

Verified in this environment (Windows 11, JDK 26, Maven 3.10): `mvn test` (70 tests), the JavaFX
scene build via `--self-check`, and a `jpackage` application image. The EXE installer requires WiX
and was not produced here.

## ADR-13 — Rooms are managed in the application, never deleted

**Context:** rooms were seeded by migration and the screen was read-only, so a real hotel could not
register its own rooms or close one for renovation without editing the database.

**Decision:** `RoomRepository` gained `add` and `update`; `BookingService` exposes `addRoom`,
`changeRoomType` and `setRoomActive`. Deactivation sets the existing `is_active` flag, which already
blocked bookings and hid the room from availability. No room is ever deleted, and renumbering is not
offered in the UI.

**Consequence:** existing reservations survive every room change and keep pointing at the same room
row, so history is never invalidated. A unique-constraint violation is translated into
`DuplicateRoomNumberException` (checked before any SQL text reaches the UI), while validation of the
number format lives in the application service. No schema migration was needed; `rooms.number` was
already `UNIQUE`.

## Deviations from the specification pack

- JavaFX 21.0.8 is used as required; the local JDK is newer than 17, and the runtime prints
  native-access warnings on JDK 26. The build targets Java 17 bytecode.
- Views are built in Java instead of FXML (the pack marks FXML as optional).
- `BookingService` additionally exposes `listRooms()`, `addRoom`, `changeRoomType` and
  `setRoomActive` so the room screen uses use cases rather than a controller-held repository.
- Migrations live in `db/migrations/*.sql` under `src/main/resources`, one statement per file.
- The specification documents in `docs/` were supplied with content offset by one filename; the
  implementation follows the content of the pack, mapped by subject.
