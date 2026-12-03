package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.service.UserReservationService;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.view.MyReservationsView;

import java.util.Objects;

/** Loads only reservations owned by the active session and routes cancellation through its scoped service. */
public final class MyReservationsController {

    private final UserReservationService reservations;
    private final UiExecutor executor;
    private final MyReservationsView view = new MyReservationsView();

    public MyReservationsController(UserReservationService reservations, UiExecutor executor) {
        this.reservations = Objects.requireNonNull(reservations, "reservations must not be null");
        this.executor = Objects.requireNonNull(executor, "executor must not be null");
        view.searchButton().setOnAction(event -> search());
    }

    public MyReservationsView view() {
        return view;
    }

    public void refresh() {
        executor.submit(reservations::myReservations,
                list -> view.setReservations(list, this::cancel),
                failure -> view.showMessage(messageFor(failure), true));
    }

    private void cancel(Reservation reservation) {
        executor.submit(() -> {
            reservations.cancelMyReservation(reservation.id().value());
            return reservations.myReservations();
        }, list -> {
            view.setReservations(list, this::cancel);
            view.showMessage("Reservation cancelled.", false);
        }, failure -> view.showMessage(messageFor(failure), true));
    }

    private void search() {
        String reservationId = view.searchValue();
        executor.submit(() -> reservations.findMyReservation(reservationId), result -> {
            if (result.isPresent()) {
                view.setReservations(java.util.List.of(result.orElseThrow()), this::cancel);
                view.showMessage("Reservation found in your account.", false);
            } else {
                view.showMessage("No reservation with that ID was found in your account.", true);
            }
        }, failure -> view.showMessage(messageFor(failure), true));
    }

    private static String messageFor(Throwable failure) {
        String message = failure.getMessage();
        return message == null || message.isBlank() ? "Reservations could not be loaded." : message;
    }
}
