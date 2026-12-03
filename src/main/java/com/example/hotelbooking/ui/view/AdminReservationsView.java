package com.example.hotelbooking.ui.view;

import com.example.hotelbooking.domain.model.Reservation;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Hotel-wide reservation board for the administrator console. */
public final class AdminReservationsView extends VBox {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final Label summary = new Label();
    private final VBox rows = new VBox(10);
    private final Label message = new Label();
    private final Button refreshButton = new Button("Refresh");

    public AdminReservationsView() {
        getStyleClass().add("content");
        setSpacing(16);

        Label eyebrow = new Label("ADMIN  \u00b7  BOOKINGS");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Reservations");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Every reservation in the house, newest first. Cancelling keeps the "
                + "record in history and releases the dates for new guests.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        refreshButton.getStyleClass().add("outline-button");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        summary.getStyleClass().add("chip");
        HBox toolbar = new HBox(10, summary, spacer, refreshButton);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        message.getStyleClass().add("info-label");
        message.setWrapText(true);
        message.setManaged(false);
        message.setVisible(false);

        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("reservation-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(eyebrow, title, subtitle, toolbar, message, scroll);
    }

    public Button refreshButton() {
        return refreshButton;
    }

    public void setReservations(List<Reservation> reservations, Consumer<Reservation> cancelAction) {
        rows.getChildren().clear();
        long confirmed = reservations.stream().filter(Reservation::isBlocking).count();
        long cancelled = reservations.size() - confirmed;
        long revenue = reservations.stream().filter(Reservation::isBlocking)
                .mapToLong(Reservation::totalPriceCents).sum();
        summary.setText(reservations.size() + " total  \u00b7  " + confirmed + " confirmed  \u00b7  "
                + cancelled + " cancelled  \u00b7  $"
                + String.format(Locale.ROOT, "%,.2f", revenue / 100.0) + " booked");

        if (reservations.isEmpty()) {
            Label empty = new Label("No reservations yet. Guest bookings appear here as soon as they are made.");
            empty.getStyleClass().add("page-subtitle");
            empty.setWrapText(true);
            rows.getChildren().add(empty);
            return;
        }
        for (Reservation reservation : reservations) {
            rows.getChildren().add(row(reservation, cancelAction));
        }
    }

    private VBox row(Reservation reservation, Consumer<Reservation> cancelAction) {
        Label room = new Label("Room " + reservation.room().number() + "  \u00b7  "
                + reservation.guest().name());
        room.getStyleClass().add("row-title");

        Label stay = new Label(reservation.stay().checkIn().format(DATE) + "  \u2014  "
                + reservation.stay().checkOut().format(DATE) + "  \u00b7  "
                + reservation.room().type().label());
        stay.getStyleClass().add("row-copy");

        Label reference = new Label("ID " + reservation.id().value() + "  \u00b7  booked "
                + reservation.createdAt().atZone(ZoneId.systemDefault()).toLocalDate().format(DATE));
        reference.getStyleClass().add("hint-copy");

        Label status = new Label(reservation.status().label());
        status.getStyleClass().addAll("chip",
                reservation.isBlocking() ? "chip-ok" : "chip-muted");

        Label price = new Label("$" + String.format(Locale.ROOT, "%.2f",
                reservation.totalPriceCents() / 100.0));
        price.getStyleClass().add("row-amount");

        Button copy = new Button("Copy ID");
        copy.getStyleClass().add("outline-button");
        copy.setOnAction(event -> copyId(reservation.id().value()));

        Button cancel = new Button("Cancel");
        cancel.getStyleClass().add("danger-button");
        cancel.setDisable(!reservation.isBlocking()
                || reservation.stay().checkOut().isBefore(LocalDate.now()));
        cancel.setOnAction(event -> {
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
            confirmation.setTitle("Cancel reservation");
            confirmation.setHeaderText("Cancel room " + reservation.room().number()
                    + " for " + reservation.guest().name() + "?");
            confirmation.setContentText("This releases " + reservation.stay()
                    + " and keeps the record in history.");
            confirmation.showAndWait().filter(ButtonType.OK::equals)
                    .ifPresent(ignored -> cancelAction.accept(reservation));
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(8, status, price, spacer, copy, cancel);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox card = new VBox(5, room, stay, reference, actions);
        card.getStyleClass().add("card");
        return card;
    }

    private void copyId(String reservationId) {
        ClipboardContent content = new ClipboardContent();
        content.putString(reservationId);
        Clipboard.getSystemClipboard().setContent(content);
        showMessage("Reservation ID copied.", false);
    }

    public void showMessage(String text, boolean error) {
        boolean visible = text != null && !text.isBlank();
        message.setText(visible ? text : "");
        message.setVisible(visible);
        message.setManaged(visible);
        message.getStyleClass().removeAll("info-label", "field-error");
        message.getStyleClass().add(error ? "field-error" : "info-label");
    }
}
