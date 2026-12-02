package com.example.hotelbooking.ui.view;

import com.example.hotelbooking.application.result.CancellationResult;
import com.example.hotelbooking.domain.model.Reservation;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Reservation lookup and cancellation screen. Cancellation always asks for
 * confirmation and never removes the record.
 */
public final class ReservationDetailsView extends VBox {

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final TextField idField = new TextField();
    private final Button findButton = new Button("Find reservation");
    private final Button cancelButton = new Button("Cancel reservation");
    private final Label message = new Label();
    private final Label emptyHint = new Label("Enter a reservation ID to see its details.");
    private final GridPane details = new GridPane();

    private Reservation shown;

    public ReservationDetailsView() {
        getStyleClass().add("content");
        setSpacing(14);

        Label title = new Label("Find reservation");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label("Search by reservation ID, review the stay and cancel when needed. "
                + "Cancelled reservations stay in the history.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        idField.setPromptText("R-XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX");
        idField.setPrefWidth(420);

        findButton.getStyleClass().add("primary-button");
        cancelButton.getStyleClass().add("danger-button");
        cancelButton.setDisable(true);

        HBox searchRow = new HBox(10, idField, findButton);

        emptyHint.getStyleClass().add("page-subtitle");
        emptyHint.setWrapText(true);

        details.setHgap(22);
        details.setVgap(8);
        details.setManaged(false);
        details.setVisible(false);

        message.getStyleClass().add("info-label");
        message.setWrapText(true);
        message.setManaged(false);
        message.setVisible(false);

        VBox card = new VBox(12, searchRow, emptyHint, details, cancelButton);
        card.getStyleClass().add("card");

        getChildren().addAll(title, subtitle, card, message);
    }

    public String reservationId() {
        return idField.getText();
    }

    public Reservation currentReservation() {
        return shown;
    }

    public Window window() {
        return getScene() == null ? null : getScene().getWindow();
    }

    public void showReservation(Reservation reservation) {
        shown = reservation;
        details.getChildren().clear();
        details.addRow(0, caption("Reservation ID"), value(reservation.id().value()));
        details.addRow(1, caption("Guest"), value(reservation.guest().name()
                + " \u00b7 " + reservation.guest().email()));
        details.addRow(2, caption("Room"), value(reservation.room().displayName()));
        details.addRow(3, caption("Check-in"), value(reservation.stay().checkIn().toString()));
        details.addRow(4, caption("Check-out"), value(reservation.stay().checkOut().toString()));
        details.addRow(5, caption("Nights"), value(Long.toString(reservation.stay().nights())));
        details.addRow(6, caption("Status"), value(reservation.status().label()));
        details.addRow(7, caption("Created"), value(TIMESTAMP_FORMAT.format(reservation.createdAt())));
        if (reservation.cancelledAt() != null) {
            details.addRow(8, caption("Cancelled"), value(TIMESTAMP_FORMAT.format(reservation.cancelledAt())));
        }

        details.setManaged(true);
        details.setVisible(true);
        emptyHint.setVisible(false);
        emptyHint.setManaged(false);
        cancelButton.setDisable(!reservation.isBlocking());
    }

    public void clearDetails() {
        shown = null;
        details.getChildren().clear();
        details.setManaged(false);
        details.setVisible(false);
        emptyHint.setVisible(true);
        emptyHint.setManaged(true);
        cancelButton.setDisable(true);
    }

    public void showCancellation(CancellationResult result) {
        if (result instanceof CancellationResult.Cancelled) {
            showMessage("Reservation cancelled. Its dates are free again and the history is kept.", false);
        } else {
            showMessage("That reservation was already cancelled.", false);
        }
    }

    public void setBusy(boolean busy) {
        findButton.setDisable(busy);
        idField.setDisable(busy);
        cancelButton.setDisable(busy || shown == null || !shown.isBlocking());
        findButton.setText(busy ? "Please wait\u2026" : "Find reservation");
    }

    public void showMessage(String text, boolean error) {
        boolean visible = text != null && !text.isBlank();
        message.setText(visible ? text : "");
        message.setVisible(visible);
        message.setManaged(visible);
        message.getStyleClass().removeAll("info-label", "field-error");
        message.getStyleClass().add(error ? "field-error" : "info-label");
    }

    private static Label caption(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }

    private static Label value(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        return label;
    }

    public Button findButton() {
        return findButton;
    }

    public Button cancelButton() {
        return cancelButton;
    }

    public static String format(Instant instant) {
        return TIMESTAMP_FORMAT.format(instant);
    }
}
