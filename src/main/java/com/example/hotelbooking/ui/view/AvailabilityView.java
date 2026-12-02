package com.example.hotelbooking.ui.view;

import com.example.hotelbooking.application.result.AvailabilityResult;
import com.example.hotelbooking.domain.model.Room;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/**
 * Availability search screen. Results are informational: the booking operation
 * re-checks availability inside its own transaction.
 */
public final class AvailabilityView extends VBox {

    private final DatePicker checkInPicker = new DatePicker();
    private final DatePicker checkOutPicker = new DatePicker();
    private final Button searchButton = new Button("Search");
    private final TableView<Room> resultsTable = new TableView<>();
    private final Button continueButton = new Button("Continue to booking");
    private final Label message = new Label();

    public AvailabilityView() {
        getStyleClass().add("content");
        setSpacing(14);

        Label title = new Label("Availability");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label("Choose the stay and see which rooms are free. "
                + "The booking is checked again when you confirm it.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        checkInPicker.setValue(LocalDate.now());
        checkOutPicker.setValue(LocalDate.now().plusDays(1));
        checkInPicker.setPrefWidth(170);
        checkOutPicker.setPrefWidth(170);

        Label checkInLabel = new Label("Check-in");
        checkInLabel.getStyleClass().add("field-label");
        Label checkOutLabel = new Label("Check-out");
        checkOutLabel.getStyleClass().add("field-label");

        VBox checkInBox = new VBox(4, checkInLabel, checkInPicker);
        VBox checkOutBox = new VBox(4, checkOutLabel, checkOutPicker);

        searchButton.getStyleClass().add("primary-button");
        continueButton.getStyleClass().add("outline-button");
        continueButton.setDisable(true);

        message.getStyleClass().add("info-label");
        message.setWrapText(true);
        message.setManaged(false);
        message.setVisible(false);

        HBox controls = new HBox(14, checkInBox, checkOutBox, searchButton, continueButton);
        controls.setAlignment(Pos.BOTTOM_LEFT);

        configureTable();

        getChildren().addAll(title, subtitle, controls, resultsTable, message);
        VBox.setVgrow(resultsTable, Priority.ALWAYS);

        resultsTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, previous, selected) ->
                        continueButton.setDisable(selected == null));
    }

    private void configureTable() {
        TableColumn<Room, String> numberColumn = new TableColumn<>("Room");
        numberColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().number()));

        TableColumn<Room, String> typeColumn = new TableColumn<>("Type");
        typeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().type().label()));

        resultsTable.getColumns().setAll(numberColumn, typeColumn);
        resultsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        resultsTable.setPlaceholder(new Label("Search a stay to list free rooms."));
    }

    public LocalDate checkIn() {
        return checkInPicker.getValue();
    }

    public LocalDate checkOut() {
        return checkOutPicker.getValue();
    }

    public void setDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn != null) {
            checkInPicker.setValue(checkIn);
        }
        if (checkOut != null) {
            checkOutPicker.setValue(checkOut);
        }
    }

    public Room selectedRoom() {
        return resultsTable.getSelectionModel().getSelectedItem();
    }

    public void setResults(AvailabilityResult result) {
        resultsTable.getItems().setAll(result.rooms());
        continueButton.setDisable(true);
        if (result.hasRooms()) {
            int count = result.rooms().size();
            showMessage(count + (count == 1 ? " room is free " : " rooms are free ")
                    + "from " + result.stay().checkIn() + " to " + result.stay().checkOut() + ".", false);
        } else {
            showMessage("No rooms are free for those dates. Try different dates.", true);
        }
    }

    public void setBusy(boolean busy) {
        searchButton.setDisable(busy);
        checkInPicker.setDisable(busy);
        checkOutPicker.setDisable(busy);
        searchButton.setText(busy ? "Searching\u2026" : "Search");
    }

    public void showMessage(String text, boolean error) {
        boolean visible = text != null && !text.isBlank();
        message.setText(visible ? text : "");
        message.setVisible(visible);
        message.setManaged(visible);
        message.getStyleClass().removeAll("info-label", "field-error");
        message.getStyleClass().add(error ? "field-error" : "info-label");
    }

    public Button searchButton() {
        return searchButton;
    }

    public Button continueButton() {
        return continueButton;
    }
}
