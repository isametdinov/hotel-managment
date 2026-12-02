package com.example.hotelbooking.ui.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Landing screen with the four reception actions and a short explanation of the
 * booking rules, so staff know why a stay ends on its check-out date.
 */
public final class DashboardView extends VBox {

    private final Button newReservationButton = new Button("New reservation");
    private final Button searchAvailabilityButton = new Button("Search availability");
    private final Button findReservationButton = new Button("Find reservation");
    private final Button roomsButton = new Button("Rooms");

    public DashboardView() {
        getStyleClass().add("content");
        setSpacing(18);

        Label title = new Label("Front desk");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label("Book rooms, check availability and look up reservations. "
                + "All data stays on this computer.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        newReservationButton.getStyleClass().add("primary-button");
        searchAvailabilityButton.getStyleClass().add("primary-button");
        findReservationButton.getStyleClass().add("outline-button");
        roomsButton.getStyleClass().add("outline-button");

        HBox actions = new HBox(10, newReservationButton, searchAvailabilityButton,
                findReservationButton, roomsButton);
        actions.setAlignment(Pos.CENTER_LEFT);

        Label rulesTitle = new Label("How bookings work");
        rulesTitle.getStyleClass().add("card-title");

        Label ruleOne = new Label("A stay covers the check-in date up to, but not including, "
                + "the check-out date. A guest checking out on 14 November frees the room for a "
                + "new check-in on that same day.");
        ruleOne.setWrapText(true);

        Label ruleTwo = new Label("A booking is refused when the room already has a confirmed "
                + "reservation for an overlapping stay. Cancelling keeps the reservation history "
                + "and releases the dates.");
        ruleTwo.setWrapText(true);

        VBox card = new VBox(8, rulesTitle, ruleOne, ruleTwo);
        card.getStyleClass().add("card");

        getChildren().addAll(title, subtitle, actions, card);
    }

    public Button newReservationButton() {
        return newReservationButton;
    }

    public Button searchAvailabilityButton() {
        return searchAvailabilityButton;
    }

    public Button findReservationButton() {
        return findReservationButton;
    }

    public Button roomsButton() {
        return roomsButton;
    }
}
