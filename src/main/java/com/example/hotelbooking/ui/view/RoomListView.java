package com.example.hotelbooking.ui.view;

import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.Room;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.List;

/**
 * Room management: add a room, change its category, and take it out of or back into
 * service. The view only collects input and renders state; the controller performs
 * the calls.
 */
public final class RoomListView extends VBox {

    private final TableView<Room> table = new TableView<>();
    private final TextField numberField = new TextField();
    private final ComboBox<RoomType> newTypeBox = new ComboBox<>();
    private final Button addButton = new Button("Add room");

    private final ComboBox<RoomType> selectedTypeBox = new ComboBox<>();
    private final Button saveTypeButton = new Button("Save category");
    private final Button toggleActiveButton = new Button("Deactivate");

    private final Button refreshButton = new Button("Refresh");
    private final Label message = new Label();
    private boolean busy;

    public RoomListView() {
        getStyleClass().add("content");
        setSpacing(14);

        Label title = new Label("Rooms");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label("Rooms registered in this hotel. Availability is calculated "
                + "for each stay, so it is not a stored room property. An inactive room keeps "
                + "its existing reservations but cannot be booked again.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        configureTable();
        configureControls();

        Label addTitle = new Label("Add a room");
        addTitle.getStyleClass().add("card-title");
        HBox addRow = new HBox(10,
                labelled("Room number", numberField),
                labelled("Category", newTypeBox),
                addButton);
        addRow.setAlignment(Pos.BOTTOM_LEFT);
        VBox addCard = new VBox(10, addTitle, addRow);
        addCard.getStyleClass().add("card");

        Label selectionTitle = new Label("Selected room");
        selectionTitle.getStyleClass().add("card-title");
        HBox selectionRow = new HBox(10,
                labelled("Category", selectedTypeBox),
                saveTypeButton,
                toggleActiveButton);
        selectionRow.setAlignment(Pos.BOTTOM_LEFT);
        VBox selectionCard = new VBox(10, selectionTitle, selectionRow);
        selectionCard.getStyleClass().add("card");

        refreshButton.getStyleClass().add("outline-button");
        HBox toolbar = new HBox(refreshButton);
        toolbar.setAlignment(Pos.CENTER_RIGHT);

        message.getStyleClass().add("info-label");
        message.setWrapText(true);
        message.setManaged(false);
        message.setVisible(false);

        getChildren().addAll(title, subtitle, addCard, toolbar, table, selectionCard, message);
        VBox.setVgrow(table, Priority.ALWAYS);
        renderSelection(null);
    }

    private void configureControls() {
        numberField.setPromptText("R9");
        numberField.setPrefColumnCount(6);
        newTypeBox.getItems().setAll(RoomType.values());
        newTypeBox.setValue(RoomType.STANDARD);

        selectedTypeBox.getItems().setAll(RoomType.values());
        for (ComboBox<RoomType> box : List.of(newTypeBox, selectedTypeBox)) {
            box.setConverter(typeConverter());
            box.setPrefWidth(150);
        }

        addButton.getStyleClass().add("primary-button");
        saveTypeButton.getStyleClass().add("outline-button");
        toggleActiveButton.getStyleClass().add("outline-button");

        table.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, selected) -> renderSelection(selected));
    }

    private void configureTable() {
        TableColumn<Room, String> numberColumn = new TableColumn<>("Room");
        numberColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().number()));

        TableColumn<Room, String> typeColumn = new TableColumn<>("Category");
        typeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().type().label()));

        TableColumn<Room, String> statusColumn = new TableColumn<>("Status");
        statusColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().isActive() ? "Active" : "Inactive"));

        table.getColumns().setAll(numberColumn, typeColumn, statusColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No rooms are registered yet."));
    }

    private VBox labelled(String labelText, javafx.scene.Node control) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        return new VBox(4, label, control);
    }

    private static StringConverter<RoomType> typeConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(RoomType type) {
                return type == null ? "" : type.label();
            }

            @Override
            public RoomType fromString(String text) {
                return null;
            }
        };
    }

    private void renderSelection(Room room) {
        selectedTypeBox.setValue(room == null ? null : room.type());
        updateSelectionControls(room);
    }

    /**
     * Enables or disables the selected-room actions without touching their values, so
     * entering the busy state cannot overwrite a category the user just chose.
     */
    private void updateSelectionControls(Room room) {
        boolean enabled = room != null && !busy;
        selectedTypeBox.setDisable(!enabled);
        saveTypeButton.setDisable(!enabled);
        toggleActiveButton.setDisable(!enabled);
        toggleActiveButton.setText(room != null && !room.isActive() ? "Activate" : "Deactivate");
    }

    public String roomNumber() {
        return numberField.getText();
    }

    public RoomType selectedNewType() {
        return newTypeBox.getValue();
    }

    public RoomType selectedType() {
        return selectedTypeBox.getValue();
    }

    public Room selectedRoom() {
        return table.getSelectionModel().getSelectedItem();
    }

    public void setRooms(List<Room> rooms) {
        Room previouslySelected = selectedRoom();
        table.getItems().setAll(rooms);
        if (previouslySelected != null) {
            table.getItems().stream()
                    .filter(room -> room.id().equals(previouslySelected.id()))
                    .findFirst()
                    .ifPresent(room -> table.getSelectionModel().select(room));
        }
    }

    public void clearNumberField() {
        numberField.clear();
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
        addButton.setDisable(busy);
        refreshButton.setDisable(busy);
        refreshButton.setText(busy ? "Loading\u2026" : "Refresh");
        numberField.setDisable(busy);
        newTypeBox.setDisable(busy);
        table.setDisable(busy);
        updateSelectionControls(selectedRoom());
    }

    public void showMessage(String text, boolean error) {
        boolean visible = text != null && !text.isBlank();
        message.setText(visible ? text : "");
        message.setVisible(visible);
        message.setManaged(visible);
        message.getStyleClass().removeAll("info-label", "field-error");
        message.getStyleClass().add(error ? "field-error" : "info-label");
    }

    public Button addButton() {
        return addButton;
    }

    public Button saveTypeButton() {
        return saveTypeButton;
    }

    public Button toggleActiveButton() {
        return toggleActiveButton;
    }

    public Button refreshButton() {
        return refreshButton;
    }
}
