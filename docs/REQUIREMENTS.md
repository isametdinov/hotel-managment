# Hotel Booking Desktop App — Documentation Pack

**Platform:** Java 17+ desktop application  
**UI:** JavaFX desktop UI (not a website, not a web UI)  
**Build:** Maven  
**Database:** SQLite  
**Packaging target:** Windows `.exe` using `jpackage`

## What this pack is

This is a coordinated set of specifications and agent prompts for building a real hotel room booking desktop application. Give the entire folder to your coding agent. The agent must read `MASTER_PROMPT.md` first and then follow the other documents in the stated order.

The application is a desktop program installed and launched on a Windows computer. It stores its data in a local SQLite database. It does not require a browser, web server, REST API, cloud service, or internet connection for normal booking operations.

## Product scope

The first version supports:
- Viewing hotel rooms.
- Searching for available rooms for a date range.
- Creating a reservation for a guest and room.
- Rejecting invalid date ranges.
- Preventing overlapping confirmed reservations for the same room.
- Cancelling reservations without deleting their history.
- Looking up a reservation by its ID.
- Displaying clear success and error messages in the desktop interface.

The same booking service must be used by every screen or workflow. Do not implement separate availability rules in the UI.

## Documents and recommended reading order

1. `MASTER_PROMPT.md` — overall agent instructions and definition of done.
2. `REQUIREMENTS.md` — functional requirements and acceptance criteria.
3. `ARCHITECTURE.md` — application layers and dependency rules.
4. `BACKEND.md` — domain model and application services.
5. `API.md` — internal Java contracts/interfaces; this is **not** a web API.
6. `DATABASE.md` — SQLite schema, migrations and concurrency protection.
7. `OOP_SOLID.md` — OOP, encapsulation, interfaces and SOLID expectations.
8. `UML.md` — class, sequence and state diagram deliverables.
9. `CONCURRENCY.md` — race condition analysis and implementation requirements.
10. `UI_DESKTOP.md` — JavaFX desktop screens and interaction rules.
11. `TESTING.md` — unit, integration, UI and concurrency tests.
12. `DEVTOOLS.md` — Maven, JavaFX, SQLite JDBC and developer workflow.
13. `BUILD_AND_PACKAGE.md` — runnable JAR and Windows EXE packaging.
14. `FOLDER_STRUCTURE.md` — required project tree.
15. `IMPLEMENTATION_STEPS.md` — phased build plan.

## Important architecture decision

Use a **modular monolith**. Keep domain logic independent of JavaFX and JDBC. The desktop UI calls application services; application services depend on repository interfaces; SQLite repositories implement those interfaces.

## Scope boundaries

Do not build:
- A website or browser interface.
- A Spring Boot application or HTTP server.
- REST endpoints.
- Microservices.
- Cloud synchronization.
- Online payments.
- AI features.
- A mandatory user-account system unless explicitly requested later.

`API.md` defines internal Java interfaces and method contracts only.

## Deployment and SQLite limitation

This is a local desktop application with a local database. It is suitable for one computer / one active application installation. SQLite supports concurrent reads and serialized writes, but a database file shared over a network by several reception computers is not the recommended deployment model. If the hotel later needs several computers booking simultaneously against one central database, revisit the storage architecture and consider a client/server database.

## Agent hand-off

Give your agent the complete directory or ZIP. Start with:

> Read `MASTER_PROMPT.md` and every referenced specification before modifying files. Inspect the repository, state the current project condition, then implement the application in the phases in `IMPLEMENTATION_STEPS.md`. Do not build a website or web API. The target is a Java 17+ JavaFX desktop application backed by SQLite and packaged as a Windows EXE.
