# DATABASE — SQLite Persistence

## 1. Database choice

Use SQLite as a local embedded database accessed through JDBC. The application does not require a separately installed database server.

Use a maintained Xerial SQLite JDBC dependency compatible with Java 17.

## 2. Database file location

Do not store the live database inside the JAR, source tree resources or a temporary directory.

Use a per-user application data directory, for example:
`%LOCALAPPDATA%/HotelBookingApp/hotel-booking.db`

Allow a configurable override for development/testing. Create parent directories if needed. Document the exact path in the application README or About/Settings screen.

## 3. Suggested schema

### rooms
- `id TEXT PRIMARY KEY`
- `number TEXT NOT NULL UNIQUE`
- `type TEXT NOT NULL`
- `is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1))`

### guests
- `id TEXT PRIMARY KEY`
- `name TEXT NOT NULL`
- `email TEXT`
- `phone TEXT`
- `created_at TEXT NOT NULL`

### reservations
- `id TEXT PRIMARY KEY`
- `guest_id TEXT NOT NULL REFERENCES guests(id)`
- `room_id TEXT NOT NULL REFERENCES rooms(id)`
- `check_in TEXT NOT NULL`
- `check_out TEXT NOT NULL`
- `status TEXT NOT NULL CHECK (status IN ('CONFIRMED','CANCELLED'))`
- `created_at TEXT NOT NULL`
- `cancelled_at TEXT`
- `CHECK (check_out > check_in)`

Store ISO-8601 date strings (`YYYY-MM-DD`) for `LocalDate`. Store instants in a consistent ISO-8601 UTC representation or epoch integer; choose one and document it.

Add indexes for:
- reservations by room and status;
- reservations by reservation ID (already primary key);
- reservations by guest;
- date-range availability query as appropriate.

## 4. Foreign keys and connection setup

Every new JDBC connection must enable:
- `PRAGMA foreign_keys = ON`
- a sensible `PRAGMA busy_timeout = 5000` (or documented value).

Consider WAL mode for improved reader/writer coexistence:
`PRAGMA journal_mode = WAL`

Set persistent journal mode during database initialization rather than repeatedly changing it on every request. WAL does not allow multiple simultaneous writers; SQLite still serializes writes.

## 5. Concurrency protection — mandatory

SQLite does not provide PostgreSQL-style exclusion constraints for date-range overlaps. Protect booking creation using a serialized write transaction:

1. Start a write transaction using `BEGIN IMMEDIATE` so the writer lock is acquired before the availability check.
2. Query for a CONFIRMED reservation for the same room satisfying:
   `existing.check_in < requested.check_out AND requested.check_in < existing.check_out`.
3. If a conflict exists, roll back and return `RoomUnavailable`.
4. Otherwise insert the CONFIRMED reservation.
5. Commit.
6. On any failure, roll back.
7. Handle `SQLITE_BUSY` / lock timeout with bounded retry and a clear user-facing failure if the database remains busy.

Important JDBC detail: `BEGIN IMMEDIATE` is a SQLite transaction-control statement. Do not combine it incorrectly with `Connection.setAutoCommit(false)` if the driver starts a deferred transaction automatically. Implement and test one consistent transaction approach. One valid approach is explicit SQL transaction control (`BEGIN IMMEDIATE`, `COMMIT`, `ROLLBACK`) while the JDBC connection remains in auto-commit mode; use try/finally and ensure rollback on exceptions. Another valid approach is a tested driver-supported transaction mode configured to acquire an immediate write lock. Document the chosen implementation.

Also consider a SQLite trigger as defense in depth that aborts an insert/update when a conflicting confirmed reservation exists. The trigger is not a substitute for the transaction strategy.

The create operation must re-check availability in the transaction. A previous search result is never a guarantee that a later booking will succeed.

## 6. Cancellation

Update status to `CANCELLED` and set `cancelled_at`. Do not delete the reservation. Availability queries must filter to `status = 'CONFIRMED'`.

## 7. Migrations

Implement a schema version table such as `schema_version` or `PRAGMA user_version`. Provide ordered migrations:
- initial schema;
- future migrations added as new numbered steps.

Migrations must be transactional where SQLite supports it. Test initialization against a clean temporary database and test reopening an already initialized database.

Do not rely solely on `CREATE TABLE IF NOT EXISTS` without tracking schema version.

## 8. Seed data

Provide an explicit development seed operation for:
- R7 — STANDARD
- R8 — DELUXE

Do not silently reinsert or overwrite production data every time the application launches. Use stable seed IDs and insert only when absent.

## 9. SQL safety

- Use `PreparedStatement` for all user-derived values.
- Use try-with-resources for Connection, Statement, PreparedStatement and ResultSet.
- Map SQL rows into domain objects at the infrastructure boundary.
- Do not leak SQL error details to the UI.
- Never concatenate user input into SQL.
- Use foreign keys and constraints to protect integrity.
