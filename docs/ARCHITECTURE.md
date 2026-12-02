# API — Internal Java Contracts (NOT a Web API)

This file defines internal application interfaces between Java classes. It does not describe HTTP endpoints. Do not create REST routes, a web server or network API.

## 1. BookingService contract

Conceptual interface:

```java
public interface BookingService {
    List<Room> findFreeRooms(DateRange stay);
    BookingResult reserve(Guest guest, UUID roomId, DateRange stay);
    CancellationResult cancel(String reservationId);
    Optional<Reservation> findReservation(String reservationId);
}
```

The implementation may use concrete request/result records if that produces a clearer design.

## 2. ReservationRepository contract

Conceptual interface:

```java
public interface ReservationRepository {
    List<Room> findActiveRooms();
    Optional<Room> findRoomById(UUID roomId);
    List<Room> findAvailableRooms(DateRange stay);
    BookingResult createReservationIfAvailable(
        Guest guest, UUID roomId, DateRange stay
    );
    Optional<Reservation> findById(String reservationId);
    CancellationResult cancel(String reservationId, Instant cancelledAt);
}
```

The actual interface may be split into `RoomRepository` and `ReservationRepository` if that better follows interface segregation. Keep it simple and cohesive.

Important: `createReservationIfAvailable` must perform conflict checking and insertion in one protected SQLite write transaction. A caller must not be able to bypass the safety guarantee by calling `hasOverlap()` and `save()` separately.

## 3. NotificationSender contract

```java
public interface NotificationSender {
    void sendBookingConfirmation(Reservation reservation);
}
```

A local adapter may log a confirmation or provide a UI notification result. Do not make the booking depend on an internet connection.

## 4. UI-to-application boundary

Controllers should call application service methods, not repository methods. Controllers must not issue SQL or create JDBC connections.

Example:
- `NewReservationController` gathers inputs.
- It constructs validated values / request data.
- It calls `BookingService.reserve(...)`.
- It handles success or expected application errors.
- It updates the view.

## 5. Error contract

Expected errors should be represented by typed exceptions or result values:
- `InvalidDateRangeException`
- `RoomNotFoundException`
- `RoomInactiveException`
- `RoomUnavailableException`
- `ReservationNotFoundException`
- `ReservationAlreadyCancelledException`
- `PersistenceException`

Use one consistent strategy. Do not mix null, magic strings and arbitrary exceptions for the same condition.

## 6. No HTTP layer

Do not add:
- `@RestController`
- Spring MVC routes.
- FastAPI.
- HTTP clients.
- JSON endpoint contracts.
- WebSocket services.

JSON may be used internally for export/import only if a later requirement asks for it; it is not part of the current booking API.
