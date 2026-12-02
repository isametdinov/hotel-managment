# UI DESKTOP — JavaFX Reception Interface

## 1. UI target

Build a native JavaFX desktop interface for Windows. It is not a website, not a browser page and not a webview.

Use JavaFX controls and optional FXML. JavaFX CSS may be used to style desktop controls.

## 2. Main screens

### Dashboard
Show:
- Application title.
- Quick actions: New Reservation, Search Availability, Find Reservation, Rooms.
- Optional summary counts (active rooms, today's arrivals) only if they can be calculated correctly.

### Room list
Show room number, type and active/inactive state. Version 1 may use pre-seeded rooms plus a simple room-management screen if room CRUD is included. Do not invent availability as a permanent room property.

### Availability search
Inputs:
- Check-in date.
- Check-out date.

Action:
- Search available rooms.

Results:
- Room number.
- Room type.
- Select room / continue to booking.

Validate `checkOut > checkIn`. Availability results can become stale; booking must re-check availability in the service/repository.

### New reservation
Inputs:
- Guest name.
- Guest email and/or phone according to chosen requirement.
- Selected room.
- Check-in.
- Check-out.

Action:
- Confirm booking.

On success:
- Display reservation ID.
- Display guest, room, dates and CONFIRMED status.
- Offer a clear route to view the reservation.

On conflict:
- Explain that the room is no longer available for those dates.
- Let staff search again.
- Do not show a false success message.

### Find reservation
Input:
- Reservation ID.

Display:
- Reservation ID.
- Guest.
- Room.
- Check-in/check-out.
- Status.
- Created/cancelled timestamps where available.

### Cancel reservation
- Show reservation details before cancellation.
- Require confirmation before changing status.
- After cancellation, show CANCELLED.
- Preserve the record.

## 3. UI behavior

- Use clear labels and sensible tab order.
- Disable submit while an operation is running to prevent accidental duplicate clicks.
- Show validation close to the relevant input.
- Use confirmation dialogs for cancellation.
- Do not display raw SQL errors or stack traces.
- Handle empty states and not-found states.
- Avoid unnecessary animation and complex visual effects.
- Keep navigation predictable.

## 4. JavaFX threading

Never block the JavaFX Application Thread with slow database operations. Use `Task`, `Service` or an executor for repository/service work. Update controls on the JavaFX thread via JavaFX task callbacks or `Platform.runLater`.

Do not create unmanaged threads for every button click. Use a bounded executor and shut it down cleanly on application exit.

## 5. Controller rules

Controllers:
- Read UI values.
- Perform basic presentation validation.
- Call application services.
- Convert results into UI state.
- Show user-friendly messages.

Controllers must not:
- Open JDBC connections.
- Write SQL.
- implement date overlap logic.
- create repositories.
- contain all booking business logic.

## 6. Accessibility and usability

- Use readable fonts and contrast.
- Ensure controls have labels.
- Avoid relying on color alone to communicate status.
- Support keyboard navigation.
- Keep the window usable at common laptop/desktop sizes.
