package com.example.hotelbooking.ui.view;

import com.example.hotelbooking.domain.model.Reservation;
import com.example.hotelbooking.domain.model.Room;
import com.example.hotelbooking.ui.validation.ValidationIssue;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * New reservation form. It only collects input and displays state; the controller
 * owns validation and the booking call.
 */
public final class NewReservationView extends VBox {

    private final TextField guestNameField = new TextField();
    private final TextField guestEmailField = new TextField();
    private final TextField guestPhoneField = new TextField();
    private final ComboBox<Room> roomBox = new ComboBox<>();
    private final DatePicker checkInPicker = new DatePicker();
    private final DatePicker checkOutPicker = new DatePicker();

    private final Label guestNameError = new Label();
    private final Label guestEmailError = new Label();
    private final Label guestPhoneError = new Label();
    private final Label stayError = new Label();
    private final Label roomError = new Label();

    private final Button confirmButton = new Button("Confirm booking");
    private final Button copyIdButton = new Button("Copy ID");
    private final CheckBox saveDetails = new CheckBox("Save name and phone to my profile");
    private final Label message = new Label();

    private final VBox resultCard = new VBox(4);
    private final Label reservationIdValue = new Label();
    private final Label reservationSummaryValue = new Label();

    private Room pendingRoom;

    public NewReservationView() {
        getStyleClass().add("content");
        setSpacing(16);

        Label title = new Label("New reservation");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label("Enter the guest, choose the room and the stay, then confirm. "
                + "A reservation ID is issued after the booking is saved.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        guestNameField.setPromptText("Maya Karimova");
        guestEmailField.setPromptText("maya@example.com");
        guestPhoneField.setPromptText("+998 90 000 00 00");
        roomBox.setPromptText("Select a room");
        roomBox.setMaxWidth(Double.MAX_VALUE);

        checkInPicker.setValue(LocalDate.now());
        checkOutPicker.setValue(LocalDate.now().plusDays(1));

        GridPane form = new GridPane();
        form.setHgap(20);
        form.setVgap(10);
        form.add(field("Guest name", guestNameField, guestNameError), 0, 0);
        form.add(field("Email", guestEmailField, guestEmailError), 1, 0);
        form.add(field("Phone (optional)", guestPhoneField, guestPhoneError), 0, 1);
        form.add(field("Room", roomBox, roomError), 1, 1);
        form.add(field("Check-in", checkInPicker, new Label()), 0, 2);
        form.add(field("Check-out", checkOutPicker, new Label()), 1, 2);
        hide(stayError);
        stayError.getStyleClass().add("field-error");
        form.add(stayError, 0, 3, 2, 1);

        confirmButton.getStyleClass().add("primary-button");
        confirmButton.setMaxWidth(Double.MAX_VALUE);

        message.getStyleClass().add("info-label");
        message.setWrapText(true);
        message.setManaged(false);
        message.setVisible(false);

        resultCard.getStyleClass().add("result-card");
        resultCard.setManaged(false);
        resultCard.setVisible(false);

        Label resultTitle = new Label("Reservation confirmed");
        resultTitle.getStyleClass().add("card-title");
        Label idCaption = new Label("Reservation ID");
        idCaption.getStyleClass().add("field-label");
        reservationIdValue.getStyleClass().add("reservation-id");
        reservationSummaryValue.setWrapText(true);
        resultCard.getChildren().addAll(resultTitle, idCaption, reservationIdValue, reservationSummaryValue);

        VBox formCard = new VBox(14, form, confirmButton);
        formCard.getStyleClass().add("card");
        saveDetails.getStyleClass().add("remember-checkbox");
        saveDetails.setVisible(false);
        saveDetails.setManaged(false);
        copyIdButton.getStyleClass().add("outline-button");
        copyIdButton.setOnAction(event -> copyReservationId());
        resultCard.getChildren().add(copyIdButton);
        formCard.getChildren().add(1, saveDetails);

        getChildren().addAll(title, subtitle, formCard, message, resultCard);
    }

    private VBox field(String labelText, Node control, Label error) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        hide(error);
        error.getStyleClass().add("field-error");
        VBox box = new VBox(4, label, control, error);
        return box;
    }

    private static void hide(Label label) {
        label.setManaged(false);
        label.setVisible(false);
    }

    private static void show(Label label, String text) {
        label.setText(text);
        label.setManaged(true);
        label.setVisible(true);
    }

    private void clearErrors() {
        for (Label label : List.of(guestNameError, guestEmailError, guestPhoneError, stayError, roomError)) {
            label.setText("");
            hide(label);
        }
    }

    public void showIssues(List<ValidationIssue> issues) {
        clearErrors();
        for (ValidationIssue issue : issues) {
            switch (issue.field()) {
                case GUEST_NAME -> show(guestNameError, issue.message());
                case GUEST_EMAIL -> show(guestEmailError, issue.message());
                case GUEST_PHONE -> show(guestPhoneError, issue.message());
                case STAY -> show(stayError, issue.message());
                case ROOM -> show(roomError, issue.message());
            }
        }
    }

    public String guestName() {
        return guestNameField.getText();
    }

    public String guestEmail() {
        return guestEmailField.getText();
    }

    public String guestPhone() {
        return guestPhoneField.getText();
    }

    public void prefillGuestDetails(String name, String email, String phone) {
        guestNameField.setText(name == null ? "" : name);
        guestEmailField.setText(email == null ? "" : email);
        guestPhoneField.setText(phone == null ? "" : phone);
        saveDetails.setSelected(false);
    }

    public void setSaveDetailsAvailable(boolean available) {
        saveDetails.setSelected(false);
        saveDetails.setVisible(available);
        saveDetails.setManaged(available);
    }

    public boolean shouldSaveDetails() {
        return saveDetails.isSelected();
    }

    public LocalDate checkIn() {
        return checkInPicker.getValue();
    }

    public LocalDate checkOut() {
        return checkOutPicker.getValue();
    }

    public Room selectedRoom() {
        return roomBox.getValue();
    }

    public void setRooms(List<Room> rooms) {
        roomBox.getItems().setAll(rooms);
        if (pendingRoom != null) {
            Room roomToSelect = pendingRoom;
            pendingRoom = null;
            selectRoom(roomToSelect);
        }
    }

    public void selectRoom(Room room) {
        if (room == null) {
            return;
        }
        Optional<Room> match = roomBox.getItems().stream()
                .filter(candidate -> candidate.id().equals(room.id()))
                .findFirst();
        if (match.isPresent()) {
            roomBox.setValue(match.get());
        } else {
            pendingRoom = room;
        }
    }

    public void setStay(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn != null) {
            checkInPicker.setValue(checkIn);
        }
        if (checkOut != null) {
            checkOutPicker.setValue(checkOut);
        }
    }

    public void setBusy(boolean busy) {
        confirmButton.setDisable(busy);
        confirmButton.setText(busy ? "Please wait\u2026" : "Confirm booking");
        for (Node control : List.of(guestNameField, guestEmailField, guestPhoneField,
                roomBox, checkInPicker, checkOutPicker)) {
            control.setDisable(busy);
        }
    }

    public void showMessage(String text, boolean error) {
        boolean visible = text != null && !text.isBlank();
        message.setText(visible ? text : "");
        message.setVisible(visible);
        message.setManaged(visible);
        message.getStyleClass().removeAll("info-label", "field-error");
        message.getStyleClass().add(error ? "field-error" : "info-label");
    }

    public void showResult(Reservation reservation) {
        reservationIdValue.setText(reservation.id().value());
        reservationSummaryValue.setText(reservation.guest().name()
                + " \u00b7 " + reservation.room().displayName()
                + " \u00b7 " + reservation.stay()
                + " \u00b7 " + reservation.status().label()
                + " \u00b7 $" + String.format(java.util.Locale.ROOT, "%.2f",
                reservation.totalPriceCents() / 100.0));
        resultCard.setManaged(true);
        resultCard.setVisible(true);
    }

    public void clearResult() {
        resultCard.setManaged(false);
        resultCard.setVisible(false);
        reservationIdValue.setText("");
        reservationSummaryValue.setText("");
    }

    public Button confirmButton() {
        return confirmButton;
    }

    private void copyReservationId() {
        ClipboardContent content = new ClipboardContent();
        content.putString(reservationIdValue.getText());
        Clipboard.getSystemClipboard().setContent(content);
        showMessage("Reservation ID copied", false);
    }
}
