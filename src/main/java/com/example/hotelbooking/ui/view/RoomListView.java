package com.example.hotelbooking.ui.view;

import com.example.hotelbooking.domain.enums.RoomType;
import com.example.hotelbooking.domain.model.Room;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Administrator room inventory.
 * <p>
 * Photographs belong to room classes: uploading one picture for Single, Duo, Lux or
 * President Lux gives every room of that class the same photo. Below the photo
 * library, rooms are listed as cards for category and service changes.
 */
public final class RoomListView extends VBox {

    private final FlowPane library = new FlowPane();
    private final FlowPane grid = new FlowPane();
    private final Map<UUID, VBox> cards = new HashMap<>();
    private final TextField numberField = new TextField();
    private final ComboBox<RoomType> newTypeBox = new ComboBox<>();
    private final Button addButton = new Button("Add a room");

    private final ComboBox<RoomType> selectedTypeBox = new ComboBox<>();
    private final Button saveTypeButton = new Button("Save category");
    private final Button toggleActiveButton = new Button("Take out of service");

    private final Button refreshButton = new Button("Refresh");
    private final Label message = new Label();
    private final Label selectedName = new Label("No room selected");
    private final Label selectedMeta = new Label("Pick a room card to edit its category or status.");
    private Consumer<RoomType> choosePhotoHandler = type -> { };
    private Room selectedRoom;
    private boolean busy;

    public RoomListView() {
        getStyleClass().add("content");
        setSpacing(16);

        Label eyebrow = new Label("ADMIN  \u00b7  INVENTORY");
        eyebrow.getStyleClass().add("eyebrow");
        Label title = new Label("Rooms & photos");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("One photo per room class. Every Single, Duo, Lux and President "
                + "Lux room shows the same picture, so there is nothing to upload per room.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        configureControls();

        refreshButton.getStyleClass().add("outline-button");
        refreshButton.setMinWidth(Region.USE_PREF_SIZE);
        VBox titles = new VBox(4, eyebrow, title, subtitle);
        BorderPane header = new BorderPane();
        header.setLeft(titles);
        header.setRight(refreshButton);
        BorderPane.setAlignment(refreshButton, Pos.TOP_RIGHT);

        Label addTitle = new Label("Add a room");
        addTitle.getStyleClass().add("card-title");
        HBox addRow = new HBox(12,
                addTitle,
                labelled("Room number", numberField),
                labelled("Category", newTypeBox),
                addButton);
        addRow.setAlignment(Pos.BOTTOM_LEFT);
        VBox addCard = new VBox(addRow);
        addCard.getStyleClass().addAll("card", "compact-card");

        Label libraryTitle = new Label("Photo library by room class");
        libraryTitle.getStyleClass().add("card-title");
        Label libraryCopy = new Label("One picture per class. Replacing it updates every room of that class.");
        libraryCopy.getStyleClass().add("page-subtitle");
        libraryCopy.setWrapText(true);
        library.setHgap(10);
        library.setVgap(10);
        VBox libraryCard = new VBox(10, libraryTitle, libraryCopy, library);
        libraryCard.getStyleClass().add("card");

        grid.setHgap(14);
        grid.setVgap(14);
        grid.setPrefWrapLength(560);
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("reservation-scroll");
        // Lets the inventory grid give up height on small windows instead of pushing
        // the page past the status bar.
        scroll.setMinHeight(120);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox inspectorCard = buildInspector();
        HBox body = new HBox(16, scroll, inspectorCard);
        body.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(scroll, Priority.ALWAYS);
        VBox.setVgrow(body, Priority.ALWAYS);

        message.getStyleClass().add("info-label");
        message.setWrapText(true);
        message.setManaged(false);
        message.setVisible(false);

        getChildren().addAll(header, addCard, libraryCard, body, message);
    }

    private VBox buildInspector() {
        Label title = new Label("Selected room");
        title.getStyleClass().add("card-title");
        selectedName.getStyleClass().add("inspector-title");
        selectedMeta.getStyleClass().add("page-subtitle");
        selectedMeta.setWrapText(true);

        Label category = new Label("Category");
        category.getStyleClass().add("field-label");

        saveTypeButton.setMaxWidth(Double.MAX_VALUE);
        toggleActiveButton.setMaxWidth(Double.MAX_VALUE);
        VBox inspector = new VBox(8, title, selectedName, selectedMeta, category,
                selectedTypeBox, saveTypeButton, toggleActiveButton);
        inspector.getStyleClass().add("card");
        inspector.setPrefWidth(272);
        inspector.setMinWidth(272);
        return inspector;
    }

    private void configureControls() {
        numberField.setPromptText("313");
        numberField.setPrefColumnCount(5);
        newTypeBox.getItems().setAll(RoomType.values());
        newTypeBox.setValue(RoomType.SINGLE);
        selectedTypeBox.getItems().setAll(RoomType.values());
        for (ComboBox<RoomType> box : List.of(newTypeBox, selectedTypeBox)) {
            box.setConverter(typeConverter());
            box.setPrefWidth(160);
            box.setMaxWidth(Double.MAX_VALUE);
        }
        addButton.getStyleClass().add("primary-button");
        saveTypeButton.getStyleClass().add("outline-button");
        toggleActiveButton.getStyleClass().add("outline-button");
    }

    private VBox labelled(String labelText, javafx.scene.Node control) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        return new VBox(5, label, control);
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

    public void setChoosePhotoHandler(Consumer<RoomType> handler) {
        this.choosePhotoHandler = handler == null ? type -> { } : handler;
    }

    public void setRooms(List<Room> rooms, Map<RoomType, Path> images) {
        UUID previouslySelected = selectedRoom == null ? null : selectedRoom.id();
        renderLibrary(rooms, images);

        grid.getChildren().clear();
        cards.clear();
        selectedRoom = null;
        for (Room room : rooms) {
            VBox card = card(room, images.get(room.type()));
            cards.put(room.id(), card);
            grid.getChildren().add(card);
        }
        if (rooms.isEmpty()) {
            Label empty = new Label("No rooms are registered yet.");
            empty.getStyleClass().add("page-subtitle");
            grid.getChildren().add(empty);
        }
        if (previouslySelected != null) {
            rooms.stream()
                    .filter(room -> room.id().equals(previouslySelected))
                    .findFirst()
                    .ifPresent(this::select);
        }
        renderSelection();
    }

    private void renderLibrary(List<Room> rooms, Map<RoomType, Path> images) {
        library.getChildren().clear();
        Map<RoomType, Long> counts = new HashMap<>();
        for (Room room : rooms) {
            counts.merge(room.type(), 1L, Long::sum);
        }
        List<RoomType> classes = counts.keySet().stream().sorted().toList();
        if (classes.isEmpty()) {
            Label empty = new Label("Add a room to start the class photo library.");
            empty.getStyleClass().add("page-subtitle");
            library.getChildren().add(empty);
            return;
        }
        for (RoomType type : classes) {
            library.getChildren().add(libraryCard(type, images.get(type), counts.get(type)));
        }
    }

    private VBox libraryCard(RoomType type, Path image, long roomCount) {
        Label name = new Label(type.label());
        name.getStyleClass().add("room-title");
        Label count = new Label(roomCount == 1
                ? "1 room shares this photo"
                : roomCount + " rooms share this photo");
        count.getStyleClass().add("room-meta");

        Button upload = new Button(image == null ? "Upload photo" : "Replace photo");
        upload.getStyleClass().add(image == null ? "primary-button" : "outline-button");
        upload.setMaxWidth(Double.MAX_VALUE);
        upload.setOnAction(event -> choosePhotoHandler.accept(type));

        VBox body = new VBox(4, name, count, upload);
        body.getStyleClass().add("room-body");

        VBox card = new VBox(RoomPreview.photo(image, 176, 64), body);
        card.getStyleClass().add("library-card");
        card.setPrefWidth(176);
        return card;
    }

    private VBox card(Room room, Path image) {
        Label status = new Label(room.isActive() ? "Active" : "Inactive");
        status.getStyleClass().addAll("chip", room.isActive() ? "chip-ok" : "chip-muted");

        Label type = new Label(room.type().label());
        type.getStyleClass().add("chip");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox chips = new HBox(6, type, spacer, status);
        chips.setAlignment(Pos.CENTER_LEFT);

        Label number = new Label("Room " + room.number());
        number.getStyleClass().add("room-title");

        Label meta = new Label("Floor " + room.floor() + "  \u00b7  " + room.capacity()
                + (room.capacity() == 1 ? " guest" : " guests") + "  \u00b7  $"
                + String.format(Locale.ROOT, "%.2f", room.nightlyRateCents() / 100.0) + " / night");
        meta.getStyleClass().add("room-meta");

        VBox body = new VBox(6, chips, number, meta);
        body.getStyleClass().add("room-body");

        VBox card = new VBox(RoomPreview.photo(image, 246, 128), body);
        card.getStyleClass().add("admin-room-card");
        card.setPrefWidth(246);
        card.setOnMouseClicked(event -> select(room));
        return card;
    }

    private void select(Room room) {
        selectedRoom = room;
        cards.forEach((id, card) -> card.getStyleClass().remove("selected"));
        VBox card = cards.get(room.id());
        if (card != null) {
            card.getStyleClass().add("selected");
        }
        renderSelection();
    }

    private void renderSelection() {
        Room room = selectedRoom;
        boolean available = room != null;
        selectedName.setText(available ? "Room " + room.number() : "No room selected");
        selectedMeta.setText(available
                ? room.type().label() + "  \u00b7  floor " + room.floor() + "  \u00b7  $"
                        + String.format(Locale.ROOT, "%.2f", room.nightlyRateCents() / 100.0)
                        + " / night"
                : "Pick a room card to edit its category or status.");
        selectedTypeBox.setValue(available ? room.type() : null);
        updateSelectionControls();
    }

    /**
     * Enables or disables the selected-room actions without touching their values, so
     * entering the busy state cannot overwrite a category the user just chose.
     */
    private void updateSelectionControls() {
        boolean enabled = selectedRoom != null && !busy;
        selectedTypeBox.setDisable(!enabled);
        saveTypeButton.setDisable(!enabled);
        toggleActiveButton.setDisable(!enabled);
        toggleActiveButton.setText(selectedRoom != null && !selectedRoom.isActive()
                ? "Put back in service" : "Take out of service");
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
        return selectedRoom;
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
        grid.setDisable(busy);
        library.setDisable(busy);
        updateSelectionControls();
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
