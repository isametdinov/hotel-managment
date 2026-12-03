# Developer Guide

This guide explains the current codebase and the reasoning behind its important boundaries. It is
intended for someone changing or extending the application, not as a greenfield project prompt.

## 1. What the application is

LaQue is a Java 17+ JavaFX desktop application for hotel reception staff. It is built with Maven,
persists data in SQLite, and can be packaged for Windows with `jpackage`. The guest-facing name is
LaQue; the Maven artifact and executable are `hotel-booking-app` and `HotelBookingApp`.

The application supports room inventory and room photos, availability search, reservations,
cancellations, guest accounts and profiles, a separate administrator console, and optional Google
sign-in. It does not provide a website, HTTP API, cloud synchronization, payments or multi-branch
support.

## 2. Get started

Install JDK 17 or newer and Maven 3.9+ (recommended). From the repository root:

```powershell
mvn clean test
mvn javafx:run
```

The test command compiles production and test code before running all tests. For a JavaFX layout
smoke check that does not show the normal window:

```powershell
mvn javafx:run "-Djavafx.args=--self-check"
```

Expected output starts with `SELF-CHECK OK`. The helper scripts `scripts\test.ps1` and
`scripts\run-dev.ps1` provide Windows shortcuts for those workflows.

Useful entry points:

- `src/main/java/com/example/hotelbooking/Launcher.java` starts JavaFX from the class path.
- `HotelBookingApplication.java` bootstraps the application, creates the scene and shuts down
  background work.
- `config/AppConfig.java` is the composition root: it constructs repositories and services, applies
  pending database migrations, and injects dependencies into the UI.

## 3. Code layout and dependency direction

All production Java code is under
`src/main/java/com/example/hotelbooking/`.

| Package | Responsibility | Examples |
|---|---|---|
| `domain` | Business concepts, invariants, enums and typed failures; no JavaFX or SQL | `DateRange`, `Reservation`, `Room`, `ReservationId` |
| `application` | Use-case coordination and ports implemented by infrastructure | `BookingService`, `AuthService`, `ReservationRepository` |
| `infrastructure` | SQLite/JDBC persistence, migrations, OAuth and local notifications | `SqliteReservationRepository`, `MigrationRunner`, `GoogleOAuthService` |
| `ui` | JavaFX views, controllers, navigation, validation and background execution | `MainWindow`, controllers, `UiExecutor` |
| `config` | Database settings and dependency wiring | `AppConfig`, `DatabaseConfig`, `DatabasePaths` |

Keep the dependency direction: UI → application → domain. Infrastructure implements application
ports, and `AppConfig` supplies those implementations. Controllers should call services; JDBC and
SQL belong in `infrastructure.persistence`. Avoid moving business rules into JavaFX event handlers.

Views are built in Java (not FXML). Shared styling is in
`src/main/resources/ui/style/app.css`. SQL migrations are in
`src/main/resources/db/migrations/`.

## 4. Booking rules and correctness

`DateRange` is an immutable half-open interval `[checkIn, checkOut)`. Check-out must be after
check-in. The overlap rule is:

```text
a.checkIn < b.checkOut && b.checkIn < a.checkOut
```

Thus a stay ending on the date another stay begins is adjacent, not overlapping. Keep this rule
centralized; do not reimplement it in a controller or repository query with different boundaries.

Availability search is only a snapshot for display. The authoritative operation is
`SqliteReservationRepository.createReservationIfAvailable`: it starts `BEGIN IMMEDIATE`, checks for
a confirmed overlap and inserts within the same transaction. SQLite serializes competing writers,
so a second booking sees the first committed row. The insert/update overlap triggers in the schema
provide a second guard. Cancellations retain their row and timestamp but no longer block a room.
The JDBC connection stays in auto-commit mode for this explicit transaction control; do not switch
to `setAutoCommit(false)` before issuing `BEGIN IMMEDIATE`, because that can start a deferred
transaction instead.

The booking service sends a local confirmation only after the repository returns a committed
booking. A notification problem must not report a committed booking as failed. Reservation IDs are
generated independently of row counts. Room deactivation prevents future bookings but does not
delete rooms or disturb existing reservation history.

## 5. SQLite data and migrations

The default database file is:

```text
%LOCALAPPDATA%\HotelBookingApp\hotel-booking.db
```

Override resolution order:

1. JVM system property `-Dhotelbooking.db.path=C:\path\hotel-booking.db`
2. Environment variable `HOTEL_BOOKING_DB_PATH`
3. Per-user application data folder (`LOCALAPPDATA` on Windows)

Room-class photos are stored in a `room-images` directory beside the database. Keep both the
database and that directory when backing up the application data. Close the app before copying the
database; SQLite WAL sidecar files may also be present.

`MigrationRunner` tracks schema state with SQLite `PRAGMA user_version`. The ordered migration list
is defined in `SqliteSchema`; the current schema is version 11. Add schema changes as a new numbered
migration rather than editing a migration that may already have run for users. Each migration runs
transactionally. `SqliteConnectionFactory` enables foreign keys and a bounded busy timeout for every
connection; WAL mode is enabled during migration initialization.

Use prepared statements for variable values and try-with-resources for JDBC resources. Keep SQL row
mapping at the infrastructure boundary and map expected database conflicts to domain exceptions.

## 6. Accounts and Google sign-in

Guest local accounts use BCrypt password hashes, normalized email addresses, and a short per-email
cooldown after repeated failed sign-in attempts. Profiles and personal reservations are filtered by
the signed-in account in repository methods; do not replace these with UI-only filtering. Email
verification and password-reset email delivery are not implemented.

The local administrator account is created on first start only if no administrator exists. Its
initial credentials are `admin` / `admin123`; the password is stored as a hash. Change it after the
first sign-in, and do not treat these bootstrap credentials as suitable for a production deployment.

Google sign-in is optional. Configure a Google OAuth **Desktop app** client ID in the process
environment as `LAQUE_GOOGLE_CLIENT_ID`; do not add a client secret. The installed-app flow opens
the system browser and uses a loopback redirect, state, nonce and PKCE. The ID token is verified
against Google's published signing keys and checked for issuer, audience, expiry, nonce and verified
email. Unit tests use local test tokens; they do not prove a live Google client is configured.

## 7. JavaFX and background work

JavaFX controls must only be touched on the JavaFX Application Thread. Database work runs through
the fixed-size `UiExecutor`, and the result callback is posted back with `Platform.runLater`.
The executor is closed when the application stops. Keep slow I/O out of event handlers and use the
shared executor rather than starting an unmanaged thread per click.

## 8. Tests and verification

Tests live under `src/test/java/` and use JUnit 5. Repository integration tests use temporary
database files. The concurrency tests use separate connections and competing threads to verify the
no-overlapping-confirmed-bookings invariant.

Run:

```powershell
mvn clean test-compile
mvn clean test
mvn javafx:run "-Djavafx.args=--self-check"
```

The current suite contains 80 tests. When changing a domain rule, add or update focused tests for
its boundary behavior. When changing persistence, include an integration test. Do not use the
user's default database in automated tests.

## 9. Windows packaging

On Windows, install a JDK that provides `jpackage` and ensure both `jpackage` and Maven are on
`PATH`. Build an application image:

```powershell
packaging\package-windows.ps1
```

This runs `mvn clean package`, copies runtime dependencies, and creates
`target\dist\HotelBookingApp\HotelBookingApp.exe` with a private runtime. To also build an EXE
installer, install the WiX tooling required by the local JDK and run:

```powershell
packaging\package-windows.ps1 -Installer
```

The installer is written under `target\dist`. `jpackage` output is platform-specific; build and
test the Windows artifact on Windows. The application database is outside the install directory,
so upgrades and uninstall do not intentionally remove user data.

## 10. Change checklist

- Preserve the layer boundaries: UI → application → domain; SQL stays in infrastructure.
- Preserve ownership checks for account-specific reservation reads and updates.
- Keep date overlap enforcement in both the transactional booking operation and the database
  constraints/triggers.
- When changing a repository port, update every production implementation and test double.
- Add a new migration for persistent schema changes.
- Keep expensive work off the JavaFX thread and close application-owned executors on shutdown.
- Update this guide and the root README when commands, security behavior, database paths or
  packaging behavior change.
