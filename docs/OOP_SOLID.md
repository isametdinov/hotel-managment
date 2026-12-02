# MASTER PROMPT — Java Hotel Booking Desktop Application

You are a senior Java desktop software engineer. Build a complete, reliable Hotel Room Booking desktop application from the specifications in this documentation pack.

Your output must be a working project, not merely explanations, pseudo-code, disconnected snippets or mock screens.

## 1. Mandatory repository inspection

Before editing:
1. Inspect all existing project files and folders.
2. Identify Java version, Maven configuration, JavaFX version, SQLite driver, current package names, database files, tests and build scripts.
3. Identify existing working features and preserve them.
4. Read all specification files in this pack.
5. Report the existing state and a concise implementation plan.
6. If the repository already uses a suitable Java desktop stack, retain it unless there is a compelling technical reason not to. Do not replace working code just to match an example tree.

If the repository is empty, use the default stack in this prompt.

## 2. Required technology stack

- Java 17 or newer.
- JavaFX 21 (compatible with JDK 17) for the native desktop UI.
- Maven for dependency management and builds.
- SQLite for local persistent storage.
- Xerial SQLite JDBC driver.
- JUnit 5 for tests.
- SLF4J with a simple logging backend, or another small logging solution.
- `jpackage` for producing a Windows application image / `.exe` installer when run on Windows.

Do not use Spring Boot, servlet containers, REST controllers, web views, HTML/CSS browser interfaces, Node.js, React, Vue, or any web application framework.

## 3. Product description

Build a desktop application for a small hotel. Staff use the application at the reception computer. The hotel has rooms such as:
- R7 — Standard
- R8 — Deluxe

The app must let staff:
- See rooms.
- Search available rooms for check-in and check-out dates.
- Register guest details and create a reservation.
- Receive a unique reservation ID.
- Reject overlapping bookings.
- Cancel a reservation while retaining its history.
- Find a reservation by ID and view its details.

The application is a desktop program, not a website or SaaS product. It should launch from a Windows shortcut / `.exe` after packaging.

## 4. Core domain rules

### Half-open stay interval
A stay is `[check_in, check_out)`: check-in date is included; check-out date is excluded.

Example: November 12–14 occupies nights November 12 and 13. Another guest may check in November 14.

A stay is valid only if `check_out.isAfter(check_in)`.

Two stays overlap if and only if:

`A.checkIn < B.checkOut && B.checkIn < A.checkOut`

Centralize this rule in `DateRange`; do not duplicate slightly different overlap formulas throughout the project.

### Reservation statuses
At minimum:
- `CONFIRMED`
- `CANCELLED`

Cancellation changes status and records cancellation time. It does not delete the row. Cancelled reservations do not block room availability.

### No double booking
The application must prevent two confirmed reservations for the same room from overlapping, including when two booking requests occur concurrently or two application instances access the same database file.

Do not rely on a UI availability check followed by an unprotected insert. See `DATABASE.md` and `CONCURRENCY.md`.

## 5. Required domain concepts

Implement these core types:
- `Guest`
- `Room`
- `DateRange`
- `Reservation`
- `ReservationStatus`
- `BookingService`
- `ReservationRepository` (or `ReservationStore`)
- `NotificationSender` abstraction, with a local implementation appropriate for a desktop app.

The L02 seven-class model is a teaching baseline. You may add focused types such as `BookingResult`, `AvailabilityResult`, `ReservationId`, `RoomType`, repository implementations and application exceptions when they improve correctness. Do not turn the project into an overengineered framework.

## 6. Architecture

Use a layered modular monolith:
- `domain`: entities, value objects, enums and domain rules.
- `application`: use cases, service orchestration and repository ports.
- `infrastructure`: SQLite connection factory, schema/migrations and repository implementations.
- `ui`: JavaFX controllers, views, navigation and presentation models.
- `config`: application wiring and configuration.

Dependency direction:
- UI depends on application.
- Application depends on domain and abstractions.
- Infrastructure implements application/domain ports.
- Domain must not import JavaFX, JDBC or SQL classes.

The JavaFX UI must never issue SQL directly. The domain model must not know about JavaFX controls.

## 7. Desktop interface

Use JavaFX. Build a practical reception-oriented interface with:
- Dashboard / home.
- Room availability search.
- New reservation form.
- Reservation lookup / details.
- Cancellation action with confirmation.
- Room list / room status view.

The interface must be usable at normal desktop resolutions, validate inputs, show loading or disabled states where appropriate, and present clear error messages. Do not implement a browser-based UI.

Keep long-running database work off the JavaFX Application Thread. Return UI updates to the JavaFX thread safely.

## 8. Persistence

Use SQLite through JDBC. Create the database in an application data directory, not in a temporary folder and not inside the packaged application resources. Make the path configurable and show or document where the database is stored.

Use prepared statements. Enable foreign keys and a busy timeout on every connection. Use a migration/version mechanism. Do not rely only on `CREATE TABLE IF NOT EXISTS` as the entire migration strategy.

See `DATABASE.md`.

## 9. API document interpretation

`API.md` describes internal Java interfaces and method contracts such as `BookingService` and `ReservationRepository`. It does not authorize HTTP endpoints, a web server, or a REST API. Do not build a web API.

## 10. Code quality

- Use Java 17 language features conservatively.
- Use meaningful package names and class names.
- Use immutable value objects where appropriate.
- Encapsulate state and expose intentional methods.
- Prefer constructor injection.
- Use interfaces where they provide a real substitution/testing boundary.
- Use enums rather than arbitrary status strings in domain code.
- Use `LocalDate` for hotel stay dates.
- Use `BigDecimal` if prices are added later; do not use floating point for money.
- Use try-with-resources for JDBC resources.
- Never concatenate user input into SQL.
- Never generate IDs using row count + 1.
- Keep UI event handlers thin.
- Avoid static global mutable state.
- Do not add unnecessary patterns, layers or dependencies.

## 11. Tests

Implement tests for:
- Date validation and overlap boundaries.
- Reservation state transitions.
- Search results.
- Successful reservation.
- Overlap rejection.
- Cancellation and availability release.
- Lookup by ID.
- SQLite persistence and migrations.
- Concurrent booking attempts.
- UI smoke/startup checks where practical.

Tests must use temporary database files or isolated in-memory databases. They must not damage the user's real local database.

## 12. Build and packaging

Provide:
- Maven build that compiles and runs tests.
- A documented way to run from source.
- A runnable distribution strategy.
- A Windows packaging script using `jpackage`.
- Clear prerequisites and troubleshooting.

Do not claim an `.exe` has been produced unless the packaging command was actually run successfully on Windows. `jpackage` is platform-specific; a Windows installer must be built on Windows.

## 13. Agent execution rules

- Implement complete files, not partial snippets.
- Keep the project compiling after each phase.
- Run tests and fix failures.
- Do not leave core requirements as TODOs.
- Do not fake database persistence with static lists.
- Do not return success when the transaction failed.
- Do not silently remove requirements.
- If a requirement is ambiguous, choose the simplest safe behavior and document the assumption.
- Before a destructive change, explain it and request approval.

## 14. Definition of done

The app is complete when:
1. It launches as a JavaFX desktop application.
2. It persists rooms, guests and reservations in SQLite.
3. Staff can search available rooms.
4. Staff can create a reservation and receive its ID.
5. Overlapping confirmed bookings are rejected.
6. Adjacent stays sharing only the checkout/check-in date are accepted.
7. Invalid dates are rejected.
8. Cancellation retains the reservation but releases its dates.
9. Reservation lookup works for confirmed and cancelled reservations.
10. Concurrent attempts cannot create overlapping confirmed reservations.
11. Tests pass.
12. Setup, run, database location and packaging instructions are accurate.
