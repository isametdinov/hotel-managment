# IMPLEMENTATION STEPS — Agent Execution Plan

The coding agent must work in phases. Keep the project compiling and tests green as often as possible.

## Phase 0 — Inspect and plan
- Inspect repository and existing files.
- Read the entire prompt pack.
- Confirm JDK/Maven versions and existing JavaFX setup.
- Identify current features to preserve.
- Write a concise plan and assumptions.

Deliverable: inspection report and plan.

## Phase 1 — Maven and JavaFX skeleton
- Configure Maven for Java 17+ and JavaFX 21.
- Add application entry point.
- Create a minimal JavaFX window.
- Confirm `mvn clean compile` and app startup.

Deliverable: launchable desktop skeleton.

## Phase 2 — Domain model
Implement:
- Guest
- Room
- RoomType
- DateRange
- Reservation
- ReservationStatus
- focused exceptions/result types

Add unit tests for validation, overlap and reservation state.

Deliverable: tested domain layer independent of JavaFX/JDBC.

## Phase 3 — SQLite foundation
- Add SQLite JDBC.
- Implement connection factory.
- Configure foreign keys and busy timeout.
- Add schema versioning/migrations.
- Create tables, constraints and indexes.
- Add optional development seed data.

Deliverable: clean database initializes and persists data.

## Phase 4 — Repository implementation
- Define repository interfaces.
- Implement SQLite repositories.
- Map rows to domain objects.
- Use prepared statements and try-with-resources.
- Implement atomic `createReservationIfAvailable` with tested `BEGIN IMMEDIATE` transaction behavior.
- Implement cancellation and lookup.

Deliverable: repository integration tests pass.

## Phase 5 — Application services
Implement search, reserve, cancel and lookup use cases. Inject repository and notification abstractions. Map expected errors to typed results/exceptions.

Deliverable: application tests pass without JavaFX.

## Phase 6 — JavaFX desktop UI
Build dashboard, room list, availability search, reservation form, reservation lookup and cancellation flow. Keep controllers thin. Run database operations off the JavaFX thread.

Deliverable: receptionist can complete all version 1 workflows through the desktop UI.

## Phase 7 — Concurrency verification
Use multiple threads and separate connections against the same temporary SQLite file. Verify conflicting bookings cannot both commit.

Deliverable: repeatable concurrency tests and documented transaction strategy.

## Phase 8 — Quality and documentation
- Run all tests.
- Run Maven packaging.
- Check logs and error handling.
- Update README and architecture decisions.
- Add UML diagrams.
- Verify no website/server dependencies were introduced.

Deliverable: complete tested source project.

## Phase 9 — Windows packaging
On Windows:
- Configure jpackage.
- Build app image and/or EXE installer.
- Verify the packaged app on a clean Windows environment.
- Verify database location and data persistence.

Deliverable: verified Windows package or clearly documented packaging steps if the current environment cannot produce it.

## Final report required from agent
Report:
1. Features completed.
2. Architecture and package structure.
3. Database path and schema/migration approach.
4. Concurrency guarantee and how it was tested.
5. Exact tests/commands run and results.
6. How to run from source.
7. How to package for Windows.
8. Known limitations and any incomplete items.

Do not mark a phase complete if its acceptance checks have not been run.
