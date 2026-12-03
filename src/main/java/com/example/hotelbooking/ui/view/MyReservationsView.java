package com.example.hotelbooking.ui.view;

import com.example.hotelbooking.domain.model.Reservation;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

/** Owner-scoped reservation list with exact-ID clipboard and cancellation actions. */
public final class MyReservationsView extends VBox {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private final VBox rows = new VBox(10);
    private final Label message = new Label();
    private final TextField searchField = new TextField();
    private final Button searchButton = new Button("Find reservation");

    public MyReservationsView() {
        getStyleClass().add("content");
        setSpacing(14);
        Label title = new Label("My reservations");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Your stay history, status and booking details.");
        subtitle.getStyleClass().add("page-subtitle");
        message.getStyleClass().add("info-label");
        message.setManaged(false);
        message.setVisible(false);
        searchField.setPromptText("Reservation ID");
        searchField.setAccessibleText("Search your reservation ID");
        searchButton.getStyleClass().add("outline-button");
        HBox search = new HBox(8, searchField, searchButton);
        HBox.setHgrow(searchField, Priority.ALWAYS);
        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("reservation-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        getChildren().addAll(title, subtitle, search, message, scroll);
    }

    public String searchValue() {
        return searchField.getText();
    }

    public Button searchButton() {
        return searchButton;
    }

    public void setReservations(List<Reservation> reservations, Consumer<Reservation> cancelAction) {
        rows.getChildren().clear();
        if (reservations.isEmpty()) {
            Label empty = new Label("No reservations yet. Your next stay starts here.");
            empty.getStyleClass().add("page-subtitle");
            rows.getChildren().add(empty);
            return;
        }
        for (Reservation reservation : reservations) {
            rows.getChildren().add(row(reservation, cancelAction));
        }
    }

    private VBox row(Reservation reservation, Consumer<Reservation> cancelAction) {
        Label room = new Label("Room " + reservation.room().number() + "  \u00b7  "
                + reservation.room().type().label() + "  \u00b7  floor " + reservation.room().floor());
        room.getStyleClass().add("card-title");
        Label dates = new Label(reservation.stay().checkIn().format(DATE) + "  \u2014  "
                + reservation.stay().checkOut().format(DATE) + "  \u00b7  1 guest");
        dates.getStyleClass().add("page-subtitle");
        Label id = new Label("Reservation " + reservation.id().value());
        id.getStyleClass().add("reservation-id");
        Label details = new Label(reservation.status().label() + "  \u00b7  "
                + reservation.createdAt().atZone(java.time.ZoneId.systemDefault()).toLocalDate().format(DATE)
                + "  \u00b7  $" + String.format(java.util.Locale.ROOT, "%.2f",
                reservation.totalPriceCents() / 100.0));
        details.getStyleClass().add("page-subtitle");

        Button copy = new Button("Copy ID");
        copy.getStyleClass().add("outline-button");
        copy.setOnAction(event -> copyId(reservation.id().value()));
        Button cancel = new Button("Cancel");
        cancel.getStyleClass().add("danger-button");
        cancel.setDisable(!reservation.isBlocking());
        cancel.setOnAction(event -> {
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
            confirmation.setTitle("Cancel reservation");
            confirmation.setHeaderText("Cancel room " + reservation.room().number() + "?");
            confirmation.setContentText("This will release the dates " + reservation.stay() + ".");
            confirmation.showAndWait().filter(ButtonType.OK::equals)
                .ifPresent(ignored -> cancelAction.accept(reservation));
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(8, spacer, copy, cancel);
        actions.setAlignment(Pos.CENTER_RIGHT);
        VBox card = new VBox(8, room, dates, id, details, actions);
        card.getStyleClass().add("card");
        return card;
    }

    public void copyId(String reservationId) {
        ClipboardContent content = new ClipboardContent();
        content.putString(reservationId);
        Clipboard.getSystemClipboard().setContent(content);
        message.setText("Reservation ID copied");
        message.setManaged(true);
        message.setVisible(true);
    }

    public void showMessage(String text, boolean error) {
        message.setText(text == null ? "" : text);
        message.getStyleClass().removeAll("info-label", "field-error");
        message.getStyleClass().add(error ? "field-error" : "info-label");
        boolean visible = text != null && !text.isBlank();
        message.setVisible(visible);
        message.setManaged(visible);
    }
}
