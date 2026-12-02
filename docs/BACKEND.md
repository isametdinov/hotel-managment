# ARCHITECTURE — JavaFX Modular Monolith

## 1. Architecture style

Use a layered modular monolith. This is a single desktop application with one deployable unit and a local SQLite database.

Do not use microservices, Spring Boot, HTTP controllers or a browser-based frontend.

## 2. Layers

### Domain
Contains pure business concepts:
- `Guest`
- `Room`
- `DateRange`
- `Reservation`
- `ReservationStatus`
- domain exceptions and value objects

Domain classes must not import JavaFX, JDBC, SQL or file-system UI concerns.

### Application
Contains use cases:
- `SearchAvailableRooms`
- `CreateReservation`
- `CancelReservation`
- `GetReservation`
- `ListRooms`

`BookingService` may coordinate these use cases if the design remains focused. It depends on repository interfaces and notification abstractions, not concrete JDBC classes.

### Infrastructure
Contains:
- SQLite connection factory.
- Schema migration runner.
- JDBC repository implementations.
- ID generation.
- Local notification adapter / confirmation output.
- Logging and configuration.

### UI
Contains:
- JavaFX application entry point.
- Views / FXML files if used.
- Controllers.
- Navigation.
- Presentation models and UI validation.
- CSS stylesheets for JavaFX only.

JavaFX CSS is not a browser UI. Do not create HTML pages.

### Configuration / composition root
Creates infrastructure objects, injects them into application services and provides those services to UI controllers. Avoid service construction scattered through controllers.

## 3. Dependency rules

- UI -> Application.
- Application -> Domain and interfaces/ports.
- Infrastructure -> interfaces/ports and Domain.
- Domain -> no outer layer.
- Configuration -> wires concrete implementations to abstractions.

No circular dependencies.

## 4. Main booking flow

1. UI collects guest, room and stay.
2. Controller converts input to typed values and calls `BookingService`.
3. Service validates domain input.
4. Repository begins a write transaction that serializes competing writers.
5. Repository checks for an overlapping confirmed reservation.
6. Repository inserts reservation if no conflict exists.
7. Transaction commits.
8. Service returns a typed result.
9. Controller updates the UI and displays the reservation ID.

The UI availability search is informational only. The create-reservation operation must re-check availability inside the protected database transaction.

## 5. Error handling

Use domain/application exceptions or typed result objects for expected conditions:
- Invalid date range.
- Room not found.
- Room inactive.
- Room unavailable.
- Reservation not found.
- Already cancelled.
- Persistence failure.

Translate these into friendly UI messages at the presentation boundary. Do not show SQL exception text or stack traces to reception staff.

Unexpected errors should be logged with diagnostic context and shown as a generic message with a reference/log identifier where practical.

## 6. Threading

JavaFX UI code runs on the JavaFX Application Thread. Do not perform slow database operations on that thread. Use JavaFX `Task`, `Service`, or a small executor for operations that may take noticeable time. Update controls only on the JavaFX Application Thread.

SQLite writes are serialized. Configure a busy timeout and handle lock/busy errors with bounded retry where appropriate. Do not retry every exception indiscriminately.

## 7. Architecture decisions to document

Create `docs/architecture-decisions.md` recording:
- Why JavaFX is used.
- Why SQLite is appropriate for a single local installation.
- How the SQLite database file is located.
- How write concurrency is protected.
- How UI/background work is separated.
- Any deviations from this document.
