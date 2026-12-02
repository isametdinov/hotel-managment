package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.result.CancellationResult;
import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.ui.UiErrorMapper;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.view.ReservationDetailsView;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.util.Objects;
import java.util.Optional;

/**
 * Looks up reservations by ID and cancels them after an explicit confirmation.
 */
public final class ReservationDetailsController {

    private final BookingService bookingService;
    private final UiExecutor uiExecutor;
    private final UiErrorMapper errors = new UiErrorMapper();
    private final ReservationDetailsView view = new ReservationDetailsView();

    public ReservationDetailsController(BookingService bookingService, UiExecutor uiExecutor) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
        view.findButton().setOnAction(event -> find());
        view.cancelButton().setOnAction(event -> confirmCancellation());
    }

    public Node view() {
        return view;
    }

    private void find() {
        String reservationId = view.reservationId();
        if (reservationId == null || reservationId.isBlank()) {
            view.showMessage("Enter a reservation ID.", true);
            return;
        }

        view.setBusy(true);
        uiExecutor.submit(() -> bookingService.findReservation(reservationId),
                found -> {
                    view.setBusy(false);
                    if (found.isEmpty()) {
                        view.clearDetails();
                        view.showMessage("No reservation was found with that ID.", true);
                        return;
                    }
                    view.showReservation(found.get());
                    view.showMessage("", false);
                },
                failure -> {
                    view.setBusy(false);
                    view.clearDetails();
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private void confirmCancellation() {
        Reservation reservation = view.currentReservation();
        if (reservation == null) {
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Cancel reservation");
        confirmation.setHeaderText("Cancel reservation " + reservation.id().value() + "?");
        confirmation.setContentText("The room becomes available for those dates. "
                + "The reservation itself stays in the history.");
        if (view.window() != null) {
            confirmation.initOwner(view.window());
        }

        Optional<ButtonType> answer = confirmation.showAndWait();
        if (answer.isEmpty() || answer.get() != ButtonType.OK) {
            return;
        }

        view.setBusy(true);
        uiExecutor.submit(() -> bookingService.cancel(reservation.id().value()),
                result -> {
                    view.setBusy(false);
                    view.showCancellation(result);
                    reload(reservation.id().value());
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private void reload(String reservationId) {
        uiExecutor.submit(() -> bookingService.findReservation(reservationId),
                found -> found.ifPresent(view::showReservation),
                failure -> view.showMessage(errors.messageFor(failure), true));
    }
}
