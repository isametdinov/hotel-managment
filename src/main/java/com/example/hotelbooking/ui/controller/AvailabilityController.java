package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.application.service.BookingService;
import com.example.hotelbooking.domain.exception.InvalidDateRangeException;
import com.example.hotelbooking.domain.model.DateRange;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.UiErrorMapper;
import com.example.hotelbooking.ui.concurrent.UiExecutor;
import com.example.hotelbooking.ui.navigation.Navigator;
import com.example.hotelbooking.ui.view.AvailabilityView;
import javafx.scene.Node;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Runs availability searches and forwards the chosen room to the booking form.
 */
public final class AvailabilityController {

    private final BookingService bookingService;
    private final UiExecutor uiExecutor;
    private final Navigator navigator;
    private final UiErrorMapper errors = new UiErrorMapper();
    private final AvailabilityView view = new AvailabilityView();

    public AvailabilityController(BookingService bookingService,
                                  UiExecutor uiExecutor,
                                  Navigator navigator) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
        this.navigator = Objects.requireNonNull(navigator, "navigator");

        view.searchButton().setOnAction(event -> search());
        view.continueButton().setOnAction(event -> continueToBooking());
    }

    public Node view() {
        return view;
    }

    private void search() {
        LocalDate checkIn = view.checkIn();
        LocalDate checkOut = view.checkOut();
        if (checkIn == null || checkOut == null) {
            view.showMessage("Choose both a check-in and a check-out date.", true);
            return;
        }

        DateRange stay;
        try {
            stay = new DateRange(checkIn, checkOut);
        } catch (InvalidDateRangeException invalidRange) {
            view.showMessage(invalidRange.getMessage(), true);
            return;
        }

        view.setBusy(true);
        uiExecutor.submit(() -> bookingService.findFreeRooms(stay),
                result -> {
                    view.setBusy(false);
                    view.setResults(result);
                },
                failure -> {
                    view.setBusy(false);
                    view.showMessage(errors.messageFor(failure), true);
                });
    }

    private void continueToBooking() {
        Room room = view.selectedRoom();
        if (room == null) {
            view.showMessage("Select a room to continue.", true);
            return;
        }
        navigator.startReservation(view.checkIn(), view.checkOut(), room);
    }
}
