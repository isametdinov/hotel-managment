# OOP AND SOLID — Design Rules for the Hotel App

## 1. Class and object

A class is a blueprint describing data and behavior. An object is an instance of that class.

Examples:
- `Room` is a class.
- `new Room(... "R7" ...)` is an object.
- `Reservation` is a class.
- R101 and R102 are separate reservation objects.

## 2. Encapsulation

Keep state private or immutable and expose intentional operations.

Good:
- `Reservation.cancel(...)` controls a state transition.
- `DateRange` validates itself when constructed.
- `Room` exposes getters and domain behavior, not arbitrary public field mutation.

Avoid public mutable fields and unrestricted status setters.

## 3. Abstraction and interfaces

Use interfaces to describe stable contracts where multiple implementations or test substitution are useful:
- `ReservationRepository`
- `NotificationSender`

Do not create an interface for every class automatically. An interface should represent a meaningful boundary.

## 4. Composition and inheritance

Prefer composition for a reservation containing a guest, room and stay. Use inheritance only for a genuine “is-a” relationship and only when substitutability is valid.

Do not create artificial class hierarchies just to demonstrate inheritance.

## 5. SOLID

### S — Single Responsibility Principle
Each class/module should have one coherent responsibility.
- `DateRange`: date range validity and overlap.
- `BookingService`: booking use-case coordination.
- `SqliteReservationRepository`: persistence.
- `NewReservationController`: UI interaction for creating a reservation.

### O — Open/Closed Principle
Allow extensions behind stable abstractions. For example, a future email notification adapter can implement `NotificationSender` without rewriting booking rules.

### L — Liskov Substitution Principle
Implementations of an interface must honor its contract. A repository implementation must not silently skip overlap enforcement. A notification implementation must respect the expected delivery/failure contract.

### I — Interface Segregation Principle
Keep interfaces focused. Do not force a notification sender to implement room-search or cancellation operations.

### D — Dependency Inversion Principle
High-level application logic depends on abstractions, not concrete SQLite classes. Inject the repository implementation through the composition root.

## 6. Practical checks for the coding agent

For every class, answer:
1. What responsibility does it own?
2. What data does it own?
3. Which classes does it depend on?
4. Can it be tested without starting JavaFX?
5. Does it depend on a framework that belongs in an outer layer?

If a class has unrelated responsibilities, split it. If an abstraction has only one implementation and no meaningful boundary, consider whether it is necessary.
