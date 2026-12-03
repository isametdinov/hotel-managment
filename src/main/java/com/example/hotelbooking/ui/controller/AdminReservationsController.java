package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.ui.UiErrorMapper;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.view.AdminReservationsView;
import javafx.scene.Node;

import java.util.Objects;

/** Loads and cancels any reservation from the administrator console. */
public final class AdminReservationsController {

    private final BookingService bookingService;
    private final UiExecutor executor;
    private final UiErrorMapper errors = new UiErrorMapper();
    private final AdminReservationsView view = new AdminReservationsView();

    public AdminReservationsController(BookingService bookingService, UiExecutor executor) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.executor = Objects.requireNonNull(executor, "executor");
        view.refreshButton().setOnAction(event -> reload());
    }

    public Node view() {
        return view;
    }

    public void reload() {
        executor.submit(bookingService::listAllReservations,
                list -> view.setReservations(list, this::cancel),
                failure -> view.showMessage(errors.messageFor(failure), true));
    }

    private void cancel(Reservation reservation) {
        executor.submit(() -> {
            bookingService.cancel(reservation.id().value());
            return bookingService.listAllReservations();
        }, list -> {
            view.setReservations(list, this::cancel);
            view.showMessage("Reservation cancelled and the dates released.", false);
        }, failure -> view.showMessage(errors.messageFor(failure), true));
    }
}
