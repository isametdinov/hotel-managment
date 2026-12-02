package com.example.hotelbooking.ui.controller;

import com.example.hotelbooking.ui.navigation.NavSection;
import com.example.hotelbooking.ui.navigation.Navigator;
import com.example.hotelbooking.ui.view.DashboardView;
import javafx.scene.Node;

/**
 * Wires the dashboard action buttons to navigation. It holds no business logic.
 */
public final class DashboardController {

    private final DashboardView view = new DashboardView();

    public DashboardController(Navigator navigator) {
        view.newReservationButton().setOnAction(event -> navigator.show(NavSection.NEW_RESERVATION));
        view.searchAvailabilityButton().setOnAction(event -> navigator.show(NavSection.AVAILABILITY));
        view.findReservationButton().setOnAction(event -> navigator.show(NavSection.FIND_RESERVATION));
        view.roomsButton().setOnAction(event -> navigator.show(NavSection.ROOMS));
    }

    public Node view() {
        return view;
    }
}
