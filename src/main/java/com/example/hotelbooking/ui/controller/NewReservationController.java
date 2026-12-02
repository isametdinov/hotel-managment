package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.UiErrorMapper;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.validation.ReservationInput;
import com.example.hotelbooking.ui.validation.ReservationInputValidator;
import com.example.hotelbooking.ui.validation.ValidationOutcome;
import com.example.hotelbooking.ui.view.NewReservationView;
import javafx.scene.Node;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Validates the reservation form and performs the booking through the application
 * service. The availability answer produced here is never trusted: the service
 * re-checks inside the database transaction.
 */
public final class NewReservationController {

    private final BookingService bookingService;
    private final UiExecutor uiExecutor;
    private final UiErrorMapper errors = new UiErrorMapper();
    private final ReservationInputValidator validator = new ReservationInputValidator();
    private final NewReservationView view = new NewReservationView();

    public NewReservationController(BookingService bookingService, UiExecutor uiExecutor) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
        view.confirmButton().setOnAction(event -> submit());
        loadRooms();
    }

    public Node view() {
        return view;
    }

    public void prefill(LocalDate checkIn, LocalDate checkOut, Room room) {
        view.clearResult();
        view.showMessage("", false);
        view.setStay(checkIn, checkOut);
        view.selectRoom(room);
    }

    private void loadRooms() {
        view.setBusy(true);
        uiExecutor.submit(bookingService::listRooms,
                rooms -> {
                    view.setRooms(rooms.stream().filter(Room::isActive).toList());
                    view.setBusy(false);
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private void submit() {
        ReservationInput input = new ReservationInput(
                view.guestName(),
                view.guestEmail(),
                view.guestPhone(),
                view.checkIn(),
                view.checkOut(),
                view.selectedRoom());

        ValidationOutcome outcome = validator.validate(input);
        view.showIssues(outcome.issues());
        if (!outcome.isValid()) {
            view.clearResult();
            return;
        }

        view.setBusy(true);
        view.clearResult();
        view.showMessage("", false);

        uiExecutor.submit(
                () -> bookingService.reserve(outcome.guest(), outcome.room().id(), outcome.stay()),
                result -> {
                    view.setBusy(false);
                    view.showResult(result.reservation());
                    view.showMessage("Reservation saved. Give the ID below to the guest.", false);
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }
}
